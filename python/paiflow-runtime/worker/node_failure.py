"""已核中心停止事实到原节点异常；不制造Provider帧或修改原错误策略。"""
from .errors import WorkerError


def check_node_failure(ack, state_field="state"):
    value = ack.get("nodeFailure")
    if "nodeFailure" not in ack:
        return None
    if (not isinstance(value, dict) or set(value) - {"code", "message", "cause"}
            or not {"code", "message"} <= set(value)
            or type(value["code"]) is not int or value["code"] < 1
            or not isinstance(value["message"], str) or len(value["message"]) > 262144
            or value.get("cause") is not None and (not isinstance(value["cause"], str) or len(value["cause"]) > 262144)
            or ack.get(state_field) not in {"FAILED", "CANCELLED"}
            or ack.get("stopped") is not True or not isinstance(ack.get("proofId"), str)
            or not 1 <= len(ack["proofId"]) <= 512
            or ack.get("failureKind") not in {"transport", "deadline"}):
        raise WorkerError("DSL_INVALID", "原节点错误缺少同次准确停止证明")
    return value


def original_node_failure(value):
    from workflow.exception.e import CustomExceptionCM
    return CustomExceptionCM(value["code"], value["message"], cause_error=value.get("cause"))
