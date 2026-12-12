"""节点/迭代的瞬时关联信息，正式状态只保存在中心。"""
from contextlib import contextmanager
from contextvars import ContextVar


CURRENT_ITERATION_ID = ContextVar("paiflow_iteration_id", default=None)
CURRENT_NODE_ATTEMPT = ContextVar("paiflow_node_attempt", default=0)


@contextmanager
def node_attempt(ordinal):
    if type(ordinal) is not int or ordinal < 0:
        raise ValueError("节点尝试序号须为非负整数")
    token = CURRENT_NODE_ATTEMPT.set(ordinal)
    try:
        yield ordinal
    finally:
        CURRENT_NODE_ATTEMPT.reset(token)


def bind_node_attempt(value):
    ordinal = CURRENT_NODE_ATTEMPT.get()
    if ordinal:
        value['nodeAttempt'] = ordinal
    return value


@contextmanager
def iteration_scope(node_id, index):
    parent = CURRENT_ITERATION_ID.get()
    identifier = f"{node_id}:{index}"
    if parent:
        identifier = parent + "/" + identifier
    token = CURRENT_ITERATION_ID.set(identifier)
    try:
        yield identifier
    finally:
        CURRENT_ITERATION_ID.reset(token)
