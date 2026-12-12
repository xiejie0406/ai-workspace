"""正式Agent原选择与固定能力闭包；只验证中心快照，不创建执行授权。"""
import copy
import hashlib
import re
from .errors import WorkerError
from .events import _validate_payload


def normalized_plugin(raw):
    if not isinstance(raw, dict):
        raise WorkerError('DSL_INVALID', 'Agent原插件配置须为对象')
    def values(camel, snake):
        value = raw.get(camel, raw.get(snake, []))
        if not isinstance(value, list) or len(value) > 100:
            raise WorkerError('DSL_INVALID', 'Agent原选择列表超限或无效')
        return copy.deepcopy(value)
    result = {'tools': [], 'mcp_server_ids': values('mcpServerIds', 'mcp_server_ids'),
              'mcp_server_urls': values('mcpServerUrls', 'mcp_server_urls'),
              'workflow_ids': values('workflowIds', 'workflow_ids'), 'knowledge': []}
    if result['mcp_server_urls']:
        raise WorkerError('TOOL_POLICY_DENIED', 'Agent MCP只使用正式服务标识')
    for value in values('tools', 'tools'):
        if isinstance(value, str):
            value = {'tool_id': value, 'version': 'V1.0'}
        if (not isinstance(value, dict) or set(value) != {'tool_id', 'version'}
                or any(not isinstance(value[k], str) or not value[k] or len(value[k]) > 256 for k in value)):
            raise WorkerError('DSL_INVALID', 'Agent工具选择须为原tool_id/version')
        result['tools'].append(value)
    for value in values('knowledge', 'knowledge'):
        if not isinstance(value, dict):
            raise WorkerError('DSL_INVALID', 'Agent知识选择无效')
        mapping = {'topK': 'top_k', 'repoType': 'repo_type', 'repoIds': 'repo_ids', 'docIds': 'doc_ids'}
        def convert(item):
            if isinstance(item, dict):
                return {mapping.get(k, k): convert(v) for k, v in item.items()}
            if isinstance(item, list):
                return [convert(v) for v in item]
            return item
        result['knowledge'].append(convert(value))
    for field in ('mcp_server_ids', 'workflow_ids'):
        if any(not isinstance(v, str) or not v or len(v) > 256 for v in result[field]):
            raise WorkerError('DSL_INVALID', 'Agent服务/流程标识无效')
    _validate_payload(result)
    return result


def formal_agent(identifier):
    return isinstance(identifier, str) and identifier.startswith('agent:')


def check_mcp(identifier, descriptor):
    fields = {'kind', 'provider', 'legacyServerId', 'version', 'effectClass', 'tools', 'enabled'}
    if (not isinstance(descriptor, dict) or set(descriptor) != fields or descriptor['kind'] != 'mcp'
            or descriptor['provider'] != 'original-mcp' or descriptor['enabled'] is not True
            or descriptor['effectClass'] not in {'read', 'write'}
            or not isinstance(descriptor['legacyServerId'], str) or not descriptor['legacyServerId']
            or not isinstance(descriptor['version'], str) or not re.fullmatch('[0-9a-f]{64}', descriptor['version'])
            or identifier != 'mcp:' + hashlib.sha256((descriptor['legacyServerId'] + ':' + descriptor['version']).encode()).hexdigest()
            or not isinstance(descriptor['tools'], list) or len(descriptor['tools']) > 1000):
        raise WorkerError('DSL_INVALID', 'Agent正式MCP描述无效')
    paths, names = set(), set()
    for index, tool in enumerate(descriptor['tools']):
        if (not isinstance(tool, dict) or not isinstance(tool.get('name'), str) or not tool['name']
                or tool['name'] in names or not isinstance(tool.get('inputSchema'), dict)):
            raise WorkerError('DSL_INVALID', 'Agent MCP原工具定义无效或重复')
        names.add(tool['name'])
        paths.add(('tools', index, 'inputSchema'))
        if isinstance(tool.get('outputSchema'), dict):
            paths.add(('tools', index, 'outputSchema'))
    _validate_payload(descriptor, schema_paths=frozenset(paths))
    return descriptor


def closure(node, descriptor, resources):
    """返回整组Agent正式依赖，工具一个版本的多个operation均逐项核对。"""
    plugin = normalized_plugin(node['data']['nodeParam'].get('plugin', {}))
    if descriptor.get('legacyPlugin') != plugin:
        raise WorkerError('VERSION_CONFLICT', 'Agent原选择与固定版本不一致')
    expected = {}
    for item in plugin['tools']:
        key = f"tool:{item['tool_id']}:{item['version']}"
        if key in expected:
            raise WorkerError('DSL_INVALID', 'Agent原工具选择重复')
        expected[key] = ('tool', {'pluginId': item['tool_id'], 'legacyVersion': item['version']})
    for identifier in plugin['mcp_server_ids']:
        expected['mcp:' + identifier] = ('mcp', {'legacyServerId': identifier})
    for identifier in plugin['workflow_ids']:
        expected['workflow:' + identifier] = ('workflow', {'flowId': identifier})
    for index, item in enumerate(plugin['knowledge']):
        if not isinstance(item.get('match'), dict) or item.get('repo_type') not in {1, 2, 3}:
            raise WorkerError('DSL_INVALID', 'Agent知识配置无效')
        expected[f'knowledge:{index}'] = ('knowledge', {'provider': {1: 'AIUI-RAG2', 2: 'CBG-RAG', 3: 'Ragflow-RAG'}[item['repo_type']],
            'repoIds': item['match'].get('repo_ids', []), 'docIds': item['match'].get('doc_ids')})
    bindings, selections = descriptor.get('dependencyBindings'), descriptor.get('dependencySelections')
    groups = descriptor.get('dependencyGroups', {})
    if (not isinstance(bindings, dict) or not isinstance(selections, dict) or not isinstance(groups, dict)
            or set(selections) != set(expected) or set(groups) - {k for k in expected if k.startswith('tool:')}):
        raise WorkerError('VERSION_CONFLICT', 'Agent依赖选择闭包不一致')
    used = set()
    from .tool_contract import check_resource
    for key, (kind, fields) in expected.items():
        canonical = selections[key]
        identifiers = groups.get(key, [canonical])
        if (not isinstance(canonical, str) or not isinstance(identifiers, list) or not identifiers
                or any(not isinstance(v, str) for v in identifiers) or len(set(identifiers)) != len(identifiers)
                or canonical != identifiers[0]):
            raise WorkerError('VERSION_CONFLICT', 'Agent依赖组缺失或重复')
        for identifier in identifiers:
            fixed, binding = resources.get(identifier), bindings.get(identifier)
            if (not isinstance(fixed, dict) or not isinstance(binding, dict)
                    or set(binding) != {'kind', 'provider', 'version'} or binding.get('kind') != kind
                    or fixed.get('enabled') is not True or any(fixed.get(k) != v for k, v in binding.items())
                    or any(fixed.get(k) != v for k, v in fields.items())):
                raise WorkerError('VERSION_CONFLICT', 'Agent依赖不属于所选固定版本')
            if kind == 'tool':
                check_resource(identifier, fixed)
            elif kind == 'mcp':
                check_mcp(identifier, fixed)
            else:
                _validate_payload(fixed)
            used.add(identifier)
    if set(bindings) != used:
        raise WorkerError('TOOL_POLICY_DENIED', 'Agent依赖含未选择能力')
    return used


def assignment_dependencies(assignment):
    used = set()
    for node in assignment.dsl['nodes']:
        params = node['data'].get('nodeParam', {})
        identifier = params.get('agentResourceId')
        if not formal_agent(identifier):
            continue
        descriptor = assignment.resources.get(identifier)
        if (not node['id'].startswith('agent::') or node['data'].get('nodeMeta', {}).get('nodeType') != 'agent'
                or not isinstance(descriptor, dict) or descriptor.get('kind') != 'agent'
                or descriptor.get('provider') != 'original-agent' or descriptor.get('enabled') is not True
                or 'agent.invoke' not in assignment.effect_policy['allowedOperations']
                or assignment.effect_policy['mode'] != 'approved_write'):
            raise WorkerError('TOOL_POLICY_DENIED', 'Agent正式执行未获固定运行授权')
        _validate_payload(descriptor)
        used.update(closure(node, descriptor, assignment.resources))
    return used
