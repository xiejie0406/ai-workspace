"""中心固定历史的纯算法编译；复用原History和BaseLLMNode，不创建模型或访问服务。"""
from types import SimpleNamespace


def compile_history(document):
    from workflow.domain.entities.chat import HistoryItem
    from workflow.engine.entities.history import History
    from workflow.engine.nodes.base_node import BaseLLMNode
    if set(document) != {'protocol', 'kind', 'history', 'messages', 'maxTokens', 'rounds', 'source', 'domain'}:
        raise ValueError('history fields')
    history = [HistoryItem.model_validate(item) for item in document['history']]
    if len(history) > 2000 or type(document['maxTokens']) is not int or not 1 <= document['maxTokens'] <= 10000000:
        raise ValueError('history budget')
    if type(document['rounds']) is not int or not 1 <= document['rounds'] <= 1000:
        raise ValueError('history rounds')
    messages = document['messages']
    if not isinstance(messages, list) or not 1 <= len(messages) <= 2:
        raise ValueError('fixed current messages')
    if any(not isinstance(m, dict) or set(m) != {'role', 'content'} or not isinstance(m['content'], str) for m in messages):
        raise ValueError('fixed message shape')
    if messages[-1]['role'] != 'user' or len(messages) == 2 and messages[0]['role'] != 'system':
        raise ValueError('fixed message role')
    if document['kind'] == 'agent':
        processed = History.process_history(history, document['maxTokens'], document['rounds'])
        result = [{'role': item.role.value, 'content': item.content} for item in processed if item.content_type == 'text'] + messages
    elif document['kind'] == 'spark-llm':
        span = SimpleNamespace(add_info_events=lambda *args, **kwargs: None)
        node = SimpleNamespace(source=document['source'], domain=document['domain'])
        window = History(origin_history=history, max_token=document['maxTokens'], rounds=document['rounds'])
        current = BaseLLMNode._process_history(node, messages[-1]['content'], span, history_v2=window,
                                               system_input=messages[0]['content'] if len(messages) == 2 else '')
        result = BaseLLMNode._assemble_messages(node, span, current, history_v2=window)
    else:
        raise ValueError('unsupported history kind')
    return {'protocol': 'paiflow.history-semantics.v1', 'state': 'COMPLETE', 'messages': result}
