"""只在固定沙箱镜像内作为PID1运行；普通Worker/网关不调用它执行代码。

内置墙钟及输出限制不依赖网关存活。用户代码在容器子Python运行，结束后PID1退出。
"""
from __future__ import annotations
import os
import subprocess
import sys
import threading
import time


def run(code: bytes, seconds: int, limit: int) -> tuple[int, bytes]:
    if os.environ.get("PAIFLOW_CONTAINER_EXECUTION") != "isolated-v1":
        raise RuntimeError("该入口只供已隔离容器执行")
    if not isinstance(code, bytes) or not 0 < len(code) <= 256 * 1024 or not 1 <= seconds <= 600 or not 1024 <= limit <= 1024 * 1024:
        return 127, b""
    process = subprocess.Popen([sys.executable, "-I", "-B", "-"], stdin=subprocess.PIPE,
                               stdout=subprocess.PIPE, stderr=subprocess.PIPE, start_new_session=True)
    output, exceeded = bytearray(), threading.Event()
    def drain(pipe, capture):
        size = 0
        while True:
            data = pipe.read(4096)
            if not data:
                return
            size += len(data)
            if size > limit:
                exceeded.set()
                return
            if capture:
                output.extend(data)
    readers = [threading.Thread(target=drain, args=(process.stdout, True), daemon=True),
               threading.Thread(target=drain, args=(process.stderr, False), daemon=True)]
    for reader in readers:
        reader.start()
    status = 127
    try:
        process.stdin.write(code)
        process.stdin.close()
        deadline = time.monotonic() + seconds
        while process.poll() is None:
            if exceeded.is_set():
                status = 125
                return status, b""
            if time.monotonic() >= deadline:
                status = 124
                return status, b""
            time.sleep(.01)
        for reader in readers:
            reader.join(timeout=1)
        if exceeded.is_set() or any(reader.is_alive() for reader in readers):
            status = 125
            return status, b""
        status = 0 if process.returncode == 0 else 127
        return status, bytes(output) if status == 0 else b""
    finally:
        if process.poll() is None:
            process.kill()
        process.wait(timeout=2)


def main():
    # 先核容器入口标记，再读代码或启动子进程；没有宿主回退。
    if os.environ.get("PAIFLOW_CONTAINER_EXECUTION") != "isolated-v1":
        return 127
    if len(sys.argv) != 3:
        return 127
    try:
        seconds, limit = int(sys.argv[1]), int(sys.argv[2])
        status, output = run(sys.stdin.buffer.read(256 * 1024 + 1), seconds, limit)
        if status == 0:
            sys.stdout.buffer.write(output)
            sys.stdout.buffer.flush()
        return status
    except Exception:
        # 不向调用方暴露异常、源码、输入或容器环境。
        return 127


if __name__ == "__main__":
    raise SystemExit(main())
