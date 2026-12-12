"""原图片消息形状保留；Worker只传中心对象引用，私有字节由中心正式Producer读取。"""
import re
from .errors import WorkerError


def reference_message(reference):
    if not isinstance(reference, str) or not re.fullmatch(r'paiflow-file:[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}', reference):
        error = WorkerError('TOOL_POLICY_DENIED', '图片必须是中心已上传并固定到运行的对象引用')
        try:
            from .task_runner import current_context
            current_context().boundary_failure = error
        except LookupError:
            pass  # 固定私有历史编译器没有Worker上下文，仍明确拒绝非对象引用。
        raise error
    return {'role': 'user', 'content': reference, 'content_type': 'image'}
