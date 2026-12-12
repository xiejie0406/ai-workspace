"""物理沙箱协议及固定Docker参数离线检查；FakeDriver不启动Docker/HTTP/用户代码。"""
import io
import json
import os
import threading
import unittest
from unittest.mock import Mock, patch
from sandbox.runner_gateway import (RunnerConfig, RunnerRejected, DockerDriver, JobManager,
                                    LABEL, handler, request_hash)
from sandbox import container_entry

JOB = "sandbox-op:12345678-1234-4234-8234-123456789012"
IMAGE = "local/paiflow@sha256:" + "a" * 64


class FakeDriver:
    def __init__(self, config):
        self.config, self.physical, self.creates = config, {}, 0
        self.ready = threading.Event()
        self.ready.set()
        self.stop_confirmed = True
    def inspect(self, identifier):
        return self.physical.get(identifier)
    def create(self, identifier, digest, seconds):
        self.creates += 1
        self.physical[identifier] = {"Config": {"Labels": {f"{LABEL}.job": identifier,
            f"{LABEL}.request": digest, f"{LABEL}.config": self.config.fingerprint}},
            "State": {"Running": True, "Status": "running"}}
    def execute(self, identifier, code, seconds):
        if not self.ready.wait(2):
            raise RunnerRejected("TEST_WAIT")
        return '{"answer":"原沙箱输出"}\n'
    def stop(self, identifier):
        self.ready.set()
        if self.stop_confirmed:
            self.physical.pop(identifier, None)
        return self.stop_confirmed
    def release(self, identifier):
        self.physical.pop(identifier, None)


class SandboxGatewayTest(unittest.TestCase):
    def setUp(self):
        self.config = RunnerConfig(IMAGE)
        self.driver = FakeDriver(self.config)
        self.manager = JobManager(self.config, self.driver)
    def body(self, code="print('原输出')"):
        return {"jobId": JOB, "language": "python", "code": code, "timeoutSeconds": 10,
                "requestHash": request_hash(JOB, "python", code, 10)}
    def completed(self, body):
        self.manager.submit(body)
        self.manager.jobs[JOB].thread.join(2)
        return self.manager.status(JOB, body["requestHash"])
    def test_pinned_container_command_enforces_fixed_isolation_and_internal_watchdog(self):
        command = DockerDriver(self.config).create_command(JOB, self.body()["requestHash"], 10)
        for option, value in {"--network": "none", "--cap-drop": "ALL", "--user": "65532:65532",
                              "--security-opt": "no-new-privileges", "--pull=never": None,
                              "--read-only": None, "--memory": "128m", "--pids-limit": "64"}.items():
            self.assertIn(option, command)
            if value is not None:
                self.assertEqual(command[command.index(option) + 1], value)
        self.assertEqual(command[-3:], ["/opt/paiflow/container_entry.py", "10", "262144"])
        self.assertNotIn("--privileged", command)
        self.assertNotIn("--mount", command)
        self.assertNotIn("-v", command)
        self.assertNotIn(self.body()["code"], command)
    def test_failed_docker_inspect_and_rm_never_confirm_physical_absence(self):
        driver = DockerDriver(self.config)
        for outputs in [[(1, b""), (1, b"")], [(1, b""), (0, b"still-existing-id\n")]]:
            with patch.object(driver, "_run", side_effect=outputs):
                with self.assertRaises(RunnerRejected):
                    driver.inspect(JOB)
        with patch.object(driver, "_run", side_effect=[(1, b""), (1, b""), (1, b"")]):
            with self.assertRaises(RunnerRejected):
                driver.stop(JOB)
        with patch.object(driver, "_run", side_effect=[(1, b""), (0, b"")]) as command:
            self.assertIsNone(driver.inspect(JOB))
            listing = command.call_args_list[-1].args[0]
            self.assertEqual(listing[:3], ["container", "ls", "--all"])
            self.assertIn("name=^/", listing[4])
        with patch.object(driver, "_run", side_effect=[(0, b"removed"), (1, b""), (0, b"")]):
            self.assertTrue(driver.stop(JOB))

    def test_recovered_existing_created_container_is_not_a_stopping_proof(self):
        body = self.body()
        self.driver.create(JOB, body["requestHash"], 10)
        self.driver.physical[JOB]["State"] = {"Running": False, "Status": "created"}
        recovered = JobManager(self.config, self.driver)
        result = recovered.submit(body)
        self.assertEqual(result["state"], "unknown")
        self.assertFalse(result["stopped"])
        self.assertTrue(recovered.cancel(JOB, body["requestHash"])["stopped"])

    def test_hash_and_limits_reject_before_physical_create(self):
        for body in [dict(self.body(), requestHash="0" * 64), dict(self.body(), timeoutSeconds=True),
                     dict(self.body(), image="attacker"), dict(self.body(), code="x" * (256 * 1024 + 1))]:
            with self.assertRaises(RunnerRejected):
                self.manager.submit(body)
        self.assertEqual(self.driver.creates, 0)
        with self.assertRaises(RunnerRejected):
            RunnerConfig("python:latest")
    def test_same_job_replays_actual_output_without_duplicate_create_and_changed_code_is_rejected(self):
        body = self.body()
        result = self.completed(body)
        self.assertEqual(result["state"], "completed")
        self.assertTrue(result["stopped"])
        self.assertEqual(result, self.manager.submit(body))
        self.assertEqual(self.driver.creates, 1)
        with self.assertRaises(RunnerRejected):
            self.manager.submit(self.body("print('changed')"))
        self.manager.release(JOB, body["requestHash"])
        self.assertNotIn(JOB, self.manager.jobs)
    def test_gateway_restart_only_recovers_unknown_and_physical_stop_not_business_success(self):
        body = self.body()
        self.driver.create(JOB, body["requestHash"], 10)
        recovered = JobManager(self.config, self.driver)
        actual = recovered.status(JOB, body["requestHash"])
        self.assertEqual(actual["state"], "unknown")
        self.assertIsNone(actual["output"])
        self.assertFalse(actual["stopped"])
        stopped = recovered.cancel(JOB, body["requestHash"])
        self.assertEqual(stopped["state"], "cancelled")
        self.assertTrue(stopped["stopped"])
        self.assertEqual(self.driver.creates, 1)
    def test_unconfirmed_container_stop_never_returns_completed_or_release(self):
        self.driver.stop_confirmed = False
        body = self.body()
        result = self.completed(body)
        self.assertEqual(result["state"], "unknown")
        self.assertFalse(result["stopped"])
        self.assertIsNone(result["output"])
        with self.assertRaises(RunnerRejected):
            self.manager.release(JOB, body["requestHash"])
    def test_cancel_waits_for_execution_thread_and_preserves_stop_evidence(self):
        self.driver.ready.clear()
        body = self.body()
        self.manager.submit(body)
        result = self.manager.cancel(JOB, body["requestHash"])
        self.assertEqual(result["state"], "cancelled")
        self.assertTrue(result["stopped"])
        self.assertFalse(self.manager.jobs[JOB].thread.is_alive())
    def test_http_authentication_rejects_without_reading_code_or_dispatch(self):
        cls = handler(self.manager, "private-test-token-" + "x" * 32)
        request = object.__new__(cls)
        request.headers = {"Authorization": "Bearer wrong", "Content-Length": "1"}
        request.rfile = io.BytesIO(b"{")
        request.wfile = io.BytesIO()
        request.send_response, request.send_header, request.end_headers = Mock(), Mock(), Mock()
        request.path = "/v1/jobs"
        request.do_POST()
        request.send_response.assert_called_once_with(401)
        self.assertEqual(request.rfile.tell(), 0)
        self.assertEqual(json.loads(request.wfile.getvalue()), {"errorCode": "UNAUTHORIZED"})
        self.assertEqual(self.driver.creates, 0)
    def test_container_entry_refuses_host_execution_before_any_subprocess(self):
        with patch.dict(os.environ, {}, clear=True), patch.object(container_entry.subprocess, "Popen") as process:
            with self.assertRaises(RuntimeError):
                container_entry.run(b"print('must not execute')", 1, 1024)
            self.assertEqual(container_entry.main(), 127)
            process.assert_not_called()


if __name__ == "__main__":
    unittest.main()
