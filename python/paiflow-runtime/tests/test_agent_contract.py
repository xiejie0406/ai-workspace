"""正式Agent闭包原工具多operation、MCP Schema及真实原Node消费；无外部服务。"""
import base64
import copy
import hashlib
from types import SimpleNamespace
import unittest
from worker.agent_contract import closure, check_mcp, assignment_dependencies
from worker.errors import WorkerError
from worker.tool_contract import validate_assignment
from tests.test_rpa_stream_pages import TerminalPageCenter
from tests.test_remaining_nodes import capability_raw
from tests.test_worker import refresh_test_canonical
from worker.engine_adapter import create_task_runner


def tool(operation):
    identifier = 'tool:1:version:2:operation:' + base64.urlsafe_b64encode(operation.encode()).decode().rstrip('=')
    return identifier, {'kind': 'tool', 'provider': 'spark-link', 'version': '2', 'enabled': True,
        'pluginId': 'original-tool', 'operationId': operation, 'legacyVersion': 'V1.0', 'legacyAppId': 'fixed-app',
        'effectClass': 'read', 'openApiSchema': {'openapi': '3.0.0', 'paths': {'/' + operation: {'get': {
            'operationId': operation, 'responses': {'200': {'description': '原工具响应'}}}}}}}


class AgentClosureTest(unittest.TestCase):
    def sample(self):
        one, first = tool('lookup')
        two, second = tool('detail')
        node = {'id': 'agent::one', 'data': {'nodeMeta': {'nodeType': 'agent'}, 'nodeParam': {
            'plugin': {'tools': ['original-tool'], 'mcpServerIds': [], 'mcpServerUrls': [], 'workflowIds': [], 'knowledge': []},
            'agentResourceId': 'agent:fixed:' + '1' * 64}}}
        plugin = {'tools': [{'tool_id': 'original-tool', 'version': 'V1.0'}], 'mcp_server_ids': [],
                  'mcp_server_urls': [], 'workflow_ids': [], 'knowledge': []}
        resources = {one: first, two: second}
        descriptor = {'kind': 'agent', 'provider': 'original-agent', 'enabled': True, 'legacyPlugin': plugin,
            'dependencyBindings': {key: {name: value[name] for name in ('kind', 'provider', 'version')} for key, value in resources.items()},
            'dependencySelections': {'tool:original-tool:V1.0': one}, 'dependencyGroups': {'tool:original-tool:V1.0': [one, two]}}
        resources[node['data']['nodeParam']['agentResourceId']] = descriptor
        return node, descriptor, resources, {one, two}

    def test_entire_original_tool_version_can_bind_multiple_operations(self):
        node, descriptor, resources, expected = self.sample()
        self.assertEqual(closure(node, descriptor, resources), expected)
        assignment = SimpleNamespace(dsl={'nodes': [node]}, resources=resources, execution_codec='paiflow.execution.v4',
                                     effect_policy={'mode': 'approved_write', 'allowedOperations': ['agent.invoke']})
        validate_assignment(assignment)

    def test_unselected_or_replaced_operation_cannot_join_agent_scope(self):
        node, descriptor, resources, _ = self.sample()
        descriptor['dependencyGroups']['tool:original-tool:V1.0'].pop()
        with self.assertRaises(WorkerError):
            closure(node, descriptor, resources)
        node, descriptor, resources, _ = self.sample()
        resources[descriptor['dependencySelections']['tool:original-tool:V1.0']]['pluginId'] = 'other-tool'
        with self.assertRaises(WorkerError):
            closure(node, descriptor, resources)

    def test_mcp_business_schema_is_allowed_but_unknown_secret_field_is_rejected(self):
        version = '1' * 64
        descriptor = {'kind': 'mcp', 'provider': 'original-mcp', 'legacyServerId': 'fixed-server', 'version': version,
            'enabled': True, 'effectClass': 'read', 'tools': [{'name': 'lookup', 'inputSchema': {'type': 'object',
                'properties': {'token': {'type': 'string', 'default': 'business-example'}}}}]}
        identifier = 'mcp:' + hashlib.sha256(('fixed-server:' + version).encode()).hexdigest()
        check_mcp(identifier, descriptor)
        descriptor['tools'][0]['authorization'] = 'raw-secret'
        with self.assertRaises(WorkerError):
            check_mcp(identifier, descriptor)


class AgentOriginalFrameTest(unittest.IsolatedAsyncioTestCase):
    @classmethod
    def setUpClass(cls):
        from workflow.engine import dsl_engine
        from workflow.engine.callbacks import callback_handler
        super().setUpClass()

    async def test_original_first_choice_and_null_usage_keep_semantics(self):
        center = TerminalPageCenter(capability_raw('agent'))
        center.frames = [{'code': False, 'choices': [{'delta': {'content': '原答', 'reasoning_content': '原思'},
                          'finish_reason': 'stop'}, {'delta': {'content': '不选此choice'}}], 'usage': None}]
        await create_task_runner(center, heartbeat_seconds=.02).run(center.raw)
        result = center.results[-1]
        self.assertEqual(result['state'], 'COMPLETED', result)
        self.assertEqual(result['output']['outputs'], {'answer': '原答', 'REASONING_CONTENT': '原思'})

    async def test_formal_worker_original_consumes_center_frames_without_second_factory_execution(self):
        from unittest.mock import AsyncMock, patch
        raw = capability_raw('agent')
        identifier = 'agent:fixed:' + '1' * 64
        descriptor = raw['resourceSnapshots'].pop('capability')
        descriptor.update(executionMode='worker-original', dependencyGroups={})
        raw['resourceSnapshots'][identifier] = descriptor
        raw['dsl']['nodes'][1]['data']['nodeParam']['agentResourceId'] = identifier
        refresh_test_canonical(raw)
        center = TerminalPageCenter(raw)
        with patch('worker.agent_factory.consume_bound_agent', new=AsyncMock(side_effect=AssertionError('second factory'))):
            await create_task_runner(center, heartbeat_seconds=.02).run(center.raw)
        result = center.results[-1]
        self.assertEqual(result['state'], 'COMPLETED', result)
        self.assertEqual(result['output']['outputs']['answer'], '原Agent答')
        self.assertEqual(len(center.operations), 1)
