"""V4嵌套迭代的结构预检；真实批次准入由中心固定输入与事件水位裁决。"""
from collections import deque
import re
from .pure_iteration import (_object, _array, _text, _type, _boolean, _invalid,
    _budget, _reachable, _topological, _paths, _pool_keys, _output,
    PURE_TYPES, RESOURCE_TYPES, MAX_GRAPH_NODES, MAX_PATHS, MAX_PATH_LEN)


def validate_assignment(assignment):
    graph = assignment.dsl
    if getattr(assignment, 'execution_codec', None) != 'paiflow.execution.v4' or not any(
            _type(node['id']) == 'iteration' for node in graph['nodes']):
        return False
    raw_nodes = _array(graph.get('nodes'))
    if not 1 <= len(raw_nodes) <= MAX_GRAPH_NODES:
        _budget('嵌套迭代节点超过128')
    nodes, next_nodes = {}, {}
    for raw in raw_nodes:
        node = _object(raw)
        identifier = _text(node.get('id'))
        if identifier in nodes or len(identifier) > 255 or _type(identifier) not in PURE_TYPES | RESOURCE_TYPES:
            _invalid('嵌套迭代节点重复或类型无效')
        if _type(identifier) == 'iteration' and '/' in identifier:
            _invalid('迭代容器编号不能含轮次分隔符')
        data = _object(node.get('data'))
        _object(data.get('nodeParam'))
        if _boolean(_object(data.get('retryConfig', {})).get('shouldRetry', False)):
            from .errors import WorkerError
            raise WorkerError('RESOURCE_UNAVAILABLE', '迭代重试缺少中心节点尝试来源')
        nodes[identifier], next_nodes[identifier] = node, set()
    for raw in _array(graph.get('edges')):
        edge = _object(raw)
        source, target = edge.get('sourceNodeId'), edge.get('targetNodeId')
        if source not in nodes or target not in nodes:
            _invalid('迭代连线引用不存在节点')
        next_nodes[source].add(target)
    order = _topological(next_nodes)
    starts = [key for key in nodes if _type(key) == 'node-start']
    ends = {key for key in nodes if _type(key) == 'node-end'}
    if len(starts) != 1 or not ends:
        _invalid('迭代主图须有唯一开始和实际结束')
    scopes, owners = {}, {}
    pending = deque([('main', None, starts[0], ends, 0)])
    while pending:
        owner, parent, start, terminal, depth = pending.popleft()
        if depth > 8:
            _budget('嵌套迭代超过8层')
        if owner in scopes:
            _invalid('迭代开始引用循环或重复')
        members = _reachable(start, next_nodes)
        if not terminal <= members or any(next_nodes[end] for end in terminal) or any(
                not next_nodes[key] and key not in terminal for key in members) or any(
                start in targets for targets in next_nodes.values()):
            _invalid('迭代作用域须从独立开始到实际终点')
        scopes[owner] = (parent, start, terminal, members, depth)
        for key in members:
            kind = _type(key)
            if key in owners or owner == 'main' and kind.startswith('iteration-node-') or (
                    owner != 'main' and kind in {'node-start', 'node-end'}) or (
                    kind == 'iteration-node-start' and key != start):
                _invalid('节点跨迭代作用域或内部开始混用')
            owners[key] = owner
            if kind == 'iteration':
                child = nodes[key]['data']['nodeParam'].get('IterationStartNodeId')
                if child not in nodes or _type(child) != 'iteration-node-start':
                    _invalid('迭代内部开始引用无效')
                child_ends = {item for item in _reachable(child, next_nodes)
                              if _type(item) == 'iteration-node-end'}
                if len(child_ends) != 1:
                    _invalid('迭代内部须有唯一结束')
                pending.append((key, owner, child, child_ends, depth + 1))
        # 终点可多于一个，分别累加路径数量；每条最长路径仍使用原边计数。
        counts = []
        for end in terminal:
            reachable_end = {key for key in members if end in _reachable(key, next_nodes)}
            filtered = {key: targets & reachable_end for key, targets in next_nodes.items()}
            count, longest = _paths(start, end, reachable_end, order, filtered)
            counts.append(count)
            if longest > MAX_PATH_LEN:
                _budget('迭代路径长度超过64')
        if sum(counts) > MAX_PATHS:
            _budget('迭代路径超过128')
    if owners.keys() != nodes.keys() or any(owners[source] != owners[target]
            for source, targets in next_nodes.items() for target in targets):
        _invalid('迭代图含孤立节点或跨作用域连线')
    _pool_keys(nodes)
    for consumer, node in nodes.items():
        for field in _array(node['data'].get('inputs', [])):
            value = _object(_object(field.get('schema')).get('value'))
            if value.get('type') == 'literal':
                continue
            if value.get('type') != 'ref':
                _invalid('迭代输入必须有固定字面量或引用')
            content = _object(value.get('content'))
            source = content.get('nodeId')
            if source not in nodes or source == consumer:
                _invalid('迭代输入缺少固定上游')
            _output(nodes, source, content.get('name'))
            boundary, current = consumer, owners[consumer]
            while current != owners[source]:
                if current == 'main':
                    _invalid('不能读取同级或子域批次')
                boundary, current = current, scopes[current][0]
            if boundary == source or boundary not in _reachable(source, next_nodes):
                _invalid('迭代输入须在进入当前容器前完成')
    return True


def require_current_scope(context, node_id=None):
    from .node_context import CURRENT_ITERATION_ID
    from .errors import WorkerError
    path = CURRENT_ITERATION_ID.get()
    if path is None:
        return
    if context.assignment.execution_codec != 'paiflow.execution.v4' or not isinstance(path, str) or len(path) > 2048:
        raise WorkerError('ENGINE_UNSUPPORTED', '历史读取不属于固定V4迭代实例')
    graph = context.assignment.dsl
    nodes = {node['id']: node for node in graph['nodes']}
    next_nodes = {key: set() for key in nodes}
    for edge in graph['edges']:
        next_nodes[edge['sourceNodeId']].add(edge['targetNodeId'])
    starts = [key for key in nodes if _type(key) == 'node-start']
    pieces = path.split('/')
    if len(starts) != 1 or not 1 <= len(pieces) <= 8:
        raise WorkerError('ENGINE_UNSUPPORTED', '历史实例深度或主开始无效')
    members = _reachable(starts[0], next_nodes)
    for piece in pieces:
        container, separator, index = piece.rpartition(':')
        if (not separator or container not in members or _type(container) != 'iteration'
                or re.fullmatch(r'0|[1-9][0-9]?', index) is None or int(index) >= 64):
            raise WorkerError('ENGINE_UNSUPPORTED', '历史实例偏离实际容器归属')
        start = nodes[container]['data']['nodeParam'].get('IterationStartNodeId')
        if start not in nodes:
            raise WorkerError('ENGINE_UNSUPPORTED', '历史实例缺少实际内部开始')
        members = _reachable(start, next_nodes)
    if node_id is not None and node_id not in members:
        raise WorkerError('ENGINE_UNSUPPORTED', '历史节点不属于当前内部实例')
