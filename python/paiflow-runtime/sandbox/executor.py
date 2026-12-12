"""原CodeNode字符串执行端口；仅调用中心固定沙箱Job，普通Worker不执行代码。"""
from __future__ import annotations
import asyncio
import hashlib
import re
from worker.errors import WorkerError
from worker.task_runner import current_context
from worker.node_context import CURRENT_ITERATION_ID


class KnownSandboxFailure(RuntimeError):
    """中心已有真实失败和停止证明，由原CodeNode保留原错误码。"""


class CenterSandboxExecutor:
    async def execute(self, language: str, code: str, timeout: int, span=None, **kwargs) -> str:
        if language != "python" or not isinstance(code, str) or not code or len(code.encode("utf-8")) > 256 * 1024:
            raise WorkerError("DSL_INVALID", "沙箱代码语言/内容超出范围")
        if type(timeout) is not int or not 1 <= timeout <= 600:
            raise WorkerError("DSL_INVALID", "沙箱超时超出范围")
        node_id = kwargs.get("node_id")
        context = current_context()
        if not isinstance(node_id, str) or node_id not in context.node_ids or CURRENT_ITERATION_ID.get() is not None:
            raise WorkerError("TOOL_POLICY_DENIED", "沙箱必须绑定固定顶层代码节点")
        node = next((item for item in context.assignment.dsl["nodes"] if item["id"] == node_id), None)
        resource_id = node["data"].get("nodeParam", {}).get("sandboxResourceId") if node else None
        snapshot = context.assignment.resources.get(resource_id)
        if (not isinstance(resource_id, str) or not resource_id.startswith("sandbox:") or not isinstance(snapshot, dict)
                or snapshot.get("kind") != "sandbox" or snapshot.get("provider") != "isolated-docker"
                or snapshot.get("enabled") is not True or not isinstance(snapshot.get("version"), str)
                or resource_id != "sandbox:" + snapshot["version"]
                or not re.fullmatch("[a-f0-9]{64}", snapshot.get("configHash", ""))):
            raise WorkerError("RESOURCE_UNAVAILABLE", "代码节点缺少中心固定隔离沙箱用途")
        resource = await context.resource(resource_id)
        if resource != snapshot or timeout > snapshot.get("limits", {}).get("timeoutSeconds", 0):
            raise WorkerError("VERSION_CONFLICT", "固定沙箱用途或等待预算不一致")
        fixed = {"kind": "sandbox", "provider": "isolated-docker", "runId": context.assignment.run_id,
                 "workflowVersionId": context.assignment.version_id, "dslHash": context.assignment.hash,
                 "nodeId": node_id, "resourceId": resource_id, "resourceVersion": snapshot["version"],
                 "configHash": snapshot["configHash"]}
        def validate(result):
            if (not isinstance(result, dict) or any(result.get(k) != value for k, value in fixed.items())
                    or not isinstance(result.get("operationId"), str)
                    or not re.fullmatch(r"sandbox-op:[a-f0-9-]{36}", result["operationId"])
                    or result.get("state") not in {"running", "completed", "failed", "cancelled", "unknown"}
                    or type(result.get("stopped")) is not bool):
                raise WorkerError("EFFECT_UNKNOWN", "中心沙箱回执缺少固定Job与用途绑定")
            return result
        operation_id, dispatched, stopped = None, False, False
        try:
            fingerprint = hashlib.sha256(code.encode("utf-8")).hexdigest()
            dispatched = True
            result = validate(await context.operation(node_id, "sandbox.execute",
                {"language": language, "code": code, "timeoutSeconds": timeout},
                key=f"{context.assignment.run_id}:{context.assignment.attempt}:{node_id}:-:{fingerprint}:sandbox"))
            operation_id = result["operationId"]
            while True:
                context.assert_active()
                if result["operationId"] != operation_id:
                    stopped = False
                    raise WorkerError("EFFECT_UNKNOWN", "沙箱轮询回执切换了固定操作")
                state, stopped = result["state"], result["stopped"]
                if state == "completed":
                    output = result.get("output")
                    if (not stopped or not isinstance(output, str)
                            or len(output.encode("utf-8")) > snapshot["limits"]["maxOutputBytes"]
                            or result.get("outputHash") != hashlib.sha256(output.encode("utf-8")).hexdigest()):
                        stopped = False
                        raise WorkerError("EFFECT_UNKNOWN", "沙箱成功缺少完整输出/停止证明")
                    return output
                if state == "failed" and stopped:
                    raise KnownSandboxFailure("隔离沙箱代码执行失败")
                if state == "cancelled" and stopped:
                    raise WorkerError("CANCEL_REQUESTED", "中心已确认代码容器停止")
                if state == "unknown" or state == "failed" and not stopped:
                    raise WorkerError("EFFECT_UNKNOWN", "沙箱实际执行或停止结果未知")
                await asyncio.sleep(.05)
                result = validate(await context.center.sandbox_status(context.assignment.run_id,
                    context.assignment.lease_id, context.assignment.attempt, operation_id))
        except WorkerError as failure:
            context.boundary_failure = failure
            raise
        finally:
            if dispatched and operation_id is None:
                context.boundary_failure = WorkerError("EFFECT_UNKNOWN", "沙箱请求已发出但标识未确认")
            if operation_id is not None and not stopped:
                try:
                    reply = validate(await context.center.cancel_operation(context.assignment.run_id,
                        context.assignment.lease_id, context.assignment.attempt, operation_id))
                    if reply["operationId"] != operation_id or reply["stopped"] is not True:
                        raise KnownSandboxFailure("停止证明不匹配")
                except BaseException:
                    context.boundary_failure = WorkerError("EFFECT_UNKNOWN", "代码容器停止未确认")
