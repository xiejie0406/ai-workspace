"""中心沙箱的物理执行端：只在显式启动后调用Docker，不执行宿主Python代码。

不保存Run/账号/业务库。内存Job只跟踪容器物理状态；正式运行和幂等账本归中心。
源码检查/导入本模块不启动HTTP或Docker，不下载镜像。
"""
from __future__ import annotations

import argparse
import hashlib
import hmac
import json
import re
import subprocess
import threading
import time
import uuid
from dataclasses import dataclass, field
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote


SCHEMA = "paiflow.sandbox-job.v1"
MAX_BODY = 2 * 1024 * 1024
LABEL = "com.paiflow.sandbox"


class RunnerRejected(Exception):
    def __init__(self, code: str, status: int = 409):
        super().__init__(code)
        self.code, self.status = code, status


def job_name(identifier: str) -> str:
    if not isinstance(identifier, str) or not identifier.startswith("sandbox-op:"):
        raise RunnerRejected("INVALID_JOB_ID", 400)
    try:
        if str(uuid.UUID(identifier[11:])) != identifier[11:]:
            raise ValueError()
    except ValueError:
        raise RunnerRejected("INVALID_JOB_ID", 400) from None
    return "paiflow-code-" + hashlib.sha256(identifier.encode()).hexdigest()[:40]


def request_hash(identifier: str, language: str, code: str, seconds: int) -> str:
    return hashlib.sha256(f"{identifier}\n{language}\n{seconds}\n".encode() + code.encode("utf-8")).hexdigest()


@dataclass(frozen=True)
class RunnerConfig:
    image: str
    max_seconds: int = 60
    max_output_bytes: int = 256 * 1024
    max_jobs: int = 4
    memory_mb: int = 128
    cpus: int = 1
    pids: int = 64
    docker_binary: str = "docker"

    def __post_init__(self):
        # 操作方固定已存在镜像digest；标签更新/客户端字段不能改变执行镜像。
        if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._:/-]*@sha256:[a-f0-9]{64}", self.image):
            raise RunnerRejected("PINNED_IMAGE_REQUIRED", 503)
        if (type(self.max_seconds) is not int or not 1 <= self.max_seconds <= 600
                or type(self.max_output_bytes) is not int or not 1024 <= self.max_output_bytes <= 1024 * 1024
                or type(self.max_jobs) is not int or not 1 <= self.max_jobs <= 16
                or type(self.memory_mb) is not int or not 32 <= self.memory_mb <= 512
                or type(self.cpus) is not int or not 1 <= self.cpus <= 2
                or type(self.pids) is not int or not 16 <= self.pids <= 128):
            raise RunnerRejected("INVALID_RUNNER_LIMIT", 503)

    def descriptor(self):
        return {"schemaVersion": SCHEMA, "image": self.image, "network": "none",
                "readOnly": True, "user": "65532:65532", "capabilities": "none",
                "noNewPrivileges": True, "memoryMb": self.memory_mb, "cpus": self.cpus,
                "pids": self.pids, "maxSeconds": self.max_seconds, "maxOutputBytes": self.max_output_bytes}

    @property
    def fingerprint(self):
        return hashlib.sha256(json.dumps(self.descriptor(), ensure_ascii=False, sort_keys=True,
                                        separators=(",", ":")).encode()).hexdigest()


class DockerDriver:
    """固定参数数组，无shell、不透传env/host路径/挂载/镜像选择。"""
    def __init__(self, config: RunnerConfig):
        self.config = config

    def create_command(self, identifier, digest, seconds):
        c = self.config
        return [c.docker_binary, "create", "--pull=never", "--name", job_name(identifier),
                "--label", f"{LABEL}.job={identifier}", "--label", f"{LABEL}.request={digest}",
                "--label", f"{LABEL}.config={c.fingerprint}", "--network", "none", "--read-only",
                "--cap-drop", "ALL", "--security-opt", "no-new-privileges", "--user", "65532:65532",
                "--pids-limit", str(c.pids), "--memory", f"{c.memory_mb}m", "--memory-swap", f"{c.memory_mb}m",
                "--cpus", str(c.cpus), "--tmpfs", "/tmp:rw,noexec,nosuid,nodev,size=16m",
                "--ulimit", "nofile=64:64", "--ulimit", "fsize=16777216:16777216",
                "--log-driver", "local", "--log-opt", "max-size=1m", "--log-opt", "max-file=1",
                "--env", "PAIFLOW_CONTAINER_EXECUTION=isolated-v1", "--interactive", c.image, "python", "-I", "-B", "/opt/paiflow/container_entry.py", str(seconds), str(c.max_output_bytes)]

    def _run(self, args, timeout=10):
        try:
            result = subprocess.run([self.config.docker_binary, *args], stdout=subprocess.PIPE,
                                    stderr=subprocess.DEVNULL, timeout=timeout, check=False)
        except (OSError, subprocess.TimeoutExpired):
            raise RunnerRejected("DOCKER_OUTCOME_UNKNOWN", 503) from None
        if len(result.stdout) > 2 * 1024 * 1024:
            raise RunnerRejected("DOCKER_RESPONSE_LIMIT", 503)
        return result.returncode, result.stdout

    def inspect(self, identifier):
        status, output = self._run(["inspect", job_name(identifier)])
        if status != 0:
            # inspect失败也可能是daemon/权限/CLI故障，不能把它当作物理不存在。
            # 只有同daemon成功列举精确名称、且结果为空才形成不存在证明。
            listed, names = self._run(["container", "ls", "--all", "--filter",
                "name=^/" + job_name(identifier) + "$", "--format", "{{.ID}}"])
            if listed != 0 or names.strip():
                raise RunnerRejected("DOCKER_OUTCOME_UNKNOWN", 503)
            return None
        try:
            rows = json.loads(output)
            if not isinstance(rows, list) or len(rows) != 1:
                raise ValueError()
            row = rows[0]
            if row["Config"]["Labels"].get(f"{LABEL}.job") != identifier:
                raise ValueError()
            return row
        except (ValueError, KeyError, TypeError):
            raise RunnerRejected("DOCKER_JOB_PROOF_INVALID", 503) from None

    def create(self, identifier, digest, seconds):
        try:
            result = subprocess.run(self.create_command(identifier, digest, seconds), stdout=subprocess.DEVNULL,
                                    stderr=subprocess.DEVNULL, timeout=10, check=False)
        except (OSError, subprocess.TimeoutExpired):
            raise RunnerRejected("DOCKER_CREATE_UNKNOWN", 503) from None
        if result.returncode != 0:
            raise RunnerRejected("DOCKER_CREATE_REJECTED", 503)

    def stop(self, identifier):
        # rm --force确认容器已销毁，覆盖created→start并发；仅看到Running=false不足以证明稍后不会启动。
        self._run(["rm", "--force", job_name(identifier)])
        return self.inspect(identifier) is None

    def release(self, identifier):
        state = self.inspect(identifier)
        if state is not None and state.get("State", {}).get("Running") is not False:
            raise RunnerRejected("JOB_NOT_STOPPED")
        if state is not None:
            status, _ = self._run(["rm", job_name(identifier)])
            if status != 0:
                raise RunnerRejected("DOCKER_RELEASE_UNKNOWN", 503)

    def execute(self, identifier, code, seconds):
        # Python源码仅写容器stdin，不写宿主脚本/挂载目录，不经宿主exec/eval。
        process = subprocess.Popen([self.config.docker_binary, "start", "--attach", "--interactive", job_name(identifier)],
                                   stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        output, exceeded = bytearray(), threading.Event()
        def drain(pipe, capture):
            count = 0
            while True:
                chunk = pipe.read(4096)
                if not chunk:
                    return
                count += len(chunk)
                if count > self.config.max_output_bytes:
                    exceeded.set()
                    return
                if capture:
                    output.extend(chunk)
        readers = [threading.Thread(target=drain, args=(process.stdout, True), daemon=True),
                   threading.Thread(target=drain, args=(process.stderr, False), daemon=True)]
        for reader in readers:
            reader.start()
        try:
            process.stdin.write(code.encode("utf-8"))
            process.stdin.close()
            deadline = time.monotonic() + seconds
            while process.poll() is None:
                if exceeded.is_set():
                    raise RunnerRejected("OUTPUT_LIMIT")
                if time.monotonic() >= deadline:
                    raise RunnerRejected("EXECUTION_TIMEOUT")
                time.sleep(.02)
            for reader in readers:
                reader.join(timeout=2)
            if any(reader.is_alive() for reader in readers) or exceeded.is_set():
                raise RunnerRejected("OUTPUT_LIMIT")
            if process.returncode != 0:
                raise RunnerRejected("CODE_EXECUTION_FAILED")
            try:
                return output.decode("utf-8")
            except UnicodeDecodeError:
                raise RunnerRejected("OUTPUT_NOT_UTF8") from None
        finally:
            # CLI断开不等于容器停止；必须回读Docker物理状态。
            stopped = self.stop(identifier)
            if process.poll() is None:
                process.kill()
            process.wait(timeout=5)
            if not stopped:
                raise RunnerRejected("STOP_UNCONFIRMED", 503)


@dataclass
class PhysicalJob:
    identifier: str
    digest: str
    state: str = "running"
    output: str | None = None
    reason: str | None = None
    stopped: bool = False
    cancel_requested: bool = False
    thread: threading.Thread | None = field(default=None, repr=False)


class JobManager:
    def __init__(self, config: RunnerConfig, driver=None):
        self.config, self.driver = config, driver or DockerDriver(config)
        self.jobs, self.lock = {}, threading.RLock()

    def submit(self, body):
        if not isinstance(body, dict) or set(body) != {"jobId", "language", "code", "timeoutSeconds", "requestHash"}:
            raise RunnerRejected("INVALID_JOB_FIELDS", 400)
        identifier, language, code, seconds = (body[k] for k in ("jobId", "language", "code", "timeoutSeconds"))
        job_name(identifier)
        if (language != "python" or not isinstance(code, str) or not code
                or len(code.encode("utf-8")) > 256 * 1024 or type(seconds) is not int or not 1 <= seconds <= self.config.max_seconds):
            raise RunnerRejected("INVALID_CODE_OR_TIMEOUT", 400)
        digest = request_hash(identifier, language, code, seconds)
        if body["requestHash"] != digest:
            raise RunnerRejected("JOB_HASH_MISMATCH")
        with self.lock:
            if identifier in self.jobs:
                return self.status(identifier, digest)
            if len(self.jobs) >= self.config.max_jobs * 4 or sum(not j.stopped for j in self.jobs.values()) >= self.config.max_jobs:
                raise RunnerRejected("RUNNER_CAPACITY", 429)
            physical = self.driver.inspect(identifier)
            if physical is not None:
                # 网关重启后物理旧任务没有进程内输出证明，不重新启动或宣告成功。
                labels = physical.get("Config", {}).get("Labels", {})
                if labels.get(f"{LABEL}.request") != digest or labels.get(f"{LABEL}.config") != self.config.fingerprint:
                    raise RunnerRejected("JOB_BINDING_MISMATCH")
                job = PhysicalJob(identifier, digest, "unknown", stopped=False)
            else:
                self.driver.create(identifier, digest, seconds)
                job = PhysicalJob(identifier, digest)
                job.thread = threading.Thread(target=self._execute, args=(job, code, seconds), daemon=True)
            self.jobs[identifier] = job
            if job.thread is not None:
                job.thread.start()
            return self.status(identifier, digest)

    def _execute(self, job, code, seconds):
        try:
            output = self.driver.execute(job.identifier, code, seconds)
            stopped = self.driver.stop(job.identifier)
            with self.lock:
                if job.cancel_requested and stopped:
                    job.state, job.output = "cancelled", None
                elif job.state != "cancelled":
                    job.state, job.output = ("completed", output) if stopped else ("unknown", None)
                job.stopped = stopped
        except Exception as failure:
            try:
                stopped = self.driver.stop(job.identifier)
            except Exception:
                stopped = False
            with self.lock:
                if job.state != "cancelled":
                    job.state = "cancelled" if job.cancel_requested and stopped else "failed" if stopped else "unknown"
                    job.reason = failure.code if isinstance(failure, RunnerRejected) else "EXECUTOR_UNKNOWN"
                job.stopped = stopped

    def _owned(self, identifier, digest):
        job_name(identifier)
        job = self.jobs.get(identifier)
        if job is None:
            if not isinstance(digest, str) or not re.fullmatch("[a-f0-9]{64}", digest):
                raise RunnerRejected("JOB_BINDING_MISMATCH")
            physical = self.driver.inspect(identifier)
            if physical is not None:
                labels = physical.get("Config", {}).get("Labels", {})
                if labels.get(f"{LABEL}.request") != digest or labels.get(f"{LABEL}.config") != self.config.fingerprint:
                    raise RunnerRejected("JOB_BINDING_MISMATCH")
            # 重启不恢复成功/失败业务结论；只有物理存在/停止证据，可按固定ID取消。
            if len(self.jobs) >= self.config.max_jobs * 4:
                raise RunnerRejected("RUNNER_CAPACITY", 429)
            job = PhysicalJob(identifier, digest, "unknown", stopped=physical is None,
                              reason="OUTPUT_PROOF_NOT_IN_MEMORY")
            self.jobs[identifier] = job
        if job.digest != digest:
            raise RunnerRejected("JOB_BINDING_MISMATCH")
        return job

    def status(self, identifier, digest):
        with self.lock:
            job = self._owned(identifier, digest)
            return {"schemaVersion": SCHEMA, "jobId": identifier, "requestHash": digest,
                    "configHash": self.config.fingerprint, "state": job.state, "stopped": job.stopped,
                    "output": job.output if job.state == "completed" else None,
                    "outputHash": hashlib.sha256(job.output.encode()).hexdigest() if job.output is not None else None,
                    "reasonCode": job.reason}

    def cancel(self, identifier, digest):
        with self.lock:
            job = self._owned(identifier, digest)
            job.cancel_requested = True
        stopped = self.driver.stop(identifier)
        if job.thread is not None:
            job.thread.join(timeout=5)
            stopped = stopped and not job.thread.is_alive()
        with self.lock:
            if stopped and job.state not in {"completed", "failed"}:
                job.state, job.output = "cancelled", None
            job.stopped = stopped
            return self.status(identifier, digest)

    def release(self, identifier, digest):
        with self.lock:
            job = self._owned(identifier, digest)
            if not job.stopped or job.thread is not None and job.thread.is_alive():
                raise RunnerRejected("JOB_NOT_STOPPED")
            self.driver.release(identifier)
            del self.jobs[identifier]
            return {"released": True, "jobId": identifier}


def handler(manager: JobManager, token: str):
    if not isinstance(token, str) or len(token) < 24 or len(token) > 512 or any(ord(c) < 33 or ord(c) > 126 for c in token):
        raise RunnerRejected("RUNNER_TOKEN_REQUIRED", 503)
    class Handler(BaseHTTPRequestHandler):
        def setup(self):
            super().setup()
            self.connection.settimeout(5)
        def log_message(self, *_):
            pass  # 不写请求路径、源码、token和异常正文。
        def do_POST(self):
            status = 200
            try:
                if not hmac.compare_digest(self.headers.get("Authorization", ""), "Bearer " + token):
                    raise RunnerRejected("UNAUTHORIZED", 401)
                length = self.headers.get("Content-Length", "")
                if not length.isdigit() or not 0 < int(length) <= MAX_BODY:
                    raise RunnerRejected("BODY_LIMIT", 413)
                try:
                    body = json.loads(self.rfile.read(int(length)).decode("utf-8"))
                except (ValueError, UnicodeError):
                    raise RunnerRejected("INVALID_JSON", 400) from None
                path = unquote(self.path)
                if path == "/v1/jobs":
                    response = manager.submit(body)
                else:
                    match = re.fullmatch(r"/v1/jobs/(sandbox-op:[a-f0-9-]{36})/(status|cancel|release)", path)
                    if not match or not isinstance(body, dict) or set(body) != {"requestHash"}:
                        raise RunnerRejected("INVALID_ROUTE_OR_FIELDS", 400)
                    response = getattr(manager, match[2])(match[1], body["requestHash"])
            except RunnerRejected as failed:
                status, response = failed.status, {"errorCode": failed.code}
            except Exception:
                status, response = 503, {"errorCode": "GATEWAY_OUTCOME_UNKNOWN"}
            encoded = json.dumps(response, ensure_ascii=False, allow_nan=False).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(encoded)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(encoded)
    return Handler


class BoundedServer(ThreadingHTTPServer):
    daemon_threads = True
    request_queue_size = 16
    def __init__(self, *args, **kwargs):
        self._capacity = threading.BoundedSemaphore(32)
        super().__init__(*args, **kwargs)
    def process_request(self, request, client_address):
        if not self._capacity.acquire(blocking=False):
            self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except BaseException:
            self._capacity.release()
            raise
    def process_request_thread(self, request, client_address):
        try:
            super().process_request_thread(request, client_address)
        finally:
            self._capacity.release()


def main():
    parser = argparse.ArgumentParser(description="显式启动受控Docker沙箱网关；不启动若依/普通Worker")
    parser.add_argument("--config", required=True)
    args = parser.parse_args()
    config_file = Path(args.config).resolve()
    raw = json.loads(config_file.read_text(encoding="utf-8"))
    if set(raw) - {"image", "max_seconds", "max_output_bytes", "max_jobs", "memory_mb", "cpus", "pids", "docker_binary", "token_file", "listen", "port"}:
        raise RunnerRejected("INVALID_CONFIG_FIELDS", 503)
    token_file = Path(raw.pop("token_file")).resolve()
    if token_file.stat().st_size > 512:
        raise RunnerRejected("RUNNER_TOKEN_REQUIRED", 503)
    token = token_file.read_text(encoding="utf-8").strip()
    listen, port = raw.pop("listen", "127.0.0.1"), raw.pop("port", 8097)
    config = RunnerConfig(**raw)
    server = BoundedServer((listen, port), handler(JobManager(config), token))
    server.daemon_threads = True
    server.serve_forever()


if __name__ == "__main__":
    main()
