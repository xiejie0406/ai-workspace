"""原执行模板和错误handler金样；实际VariablePool，无网络或中心数据库。"""
import unittest
from types import SimpleNamespace
from unittest.mock import AsyncMock, MagicMock

from workflow.engine.dsl_engine import RetryableErrorHandler
from workflow.engine.entities.retry_config import RetryConfig
from workflow.engine.entities.variable_pool import VariablePool
from workflow.engine.entities.workflow_dsl import Node
from workflow.engine.node import NodeExecutionTemplate
from workflow.engine.nodes.entities.node_run_result import NodeRunResult, WorkflowNodeExecutionStatus
from workflow.exception.e import CustomException
from workflow.exception.errors.err_code import CodeEnum
from workflow.extensions.otlp.trace.span import Span


class OriginalRetryFailureTest(unittest.IsolatedAsyncioTestCase):
    def context(self, strategy=1):
        definition = Node.model_validate({'id': 'plugin::test', 'data': {
            'nodeMeta': {'nodeType': 'plugin', 'aliasName': '原工具'},
            'nodeParam': {}, 'inputs': [], 'outputs': [
                {'name': 'answer', 'schema': {'type': 'string'}, 'required': False}]}})
        pool = VariablePool([definition])
        node = SimpleNamespace(node_id='plugin::test', node_alias_name='原工具',
                               node_type='plugin', node_log=MagicMock(),
                               node_instance=SimpleNamespace(input_identifier=[], retry_config=RetryConfig(
                                   shouldRetry=True, maxRetries=1, errorStrategy=strategy,
                                   customOutput={'answer': '固定返回'})))
        context = SimpleNamespace(variable_pool=pool, callback=SimpleNamespace(on_node_end=AsyncMock()),
                                  event_log_trace=MagicMock())
        return node, context

    async def test_actual_template_raises_same_inner_exception_without_22302_rewrap(self):
        node, _ = self.context()
        template = NodeExecutionTemplate.__new__(NodeExecutionTemplate)
        template.node = node
        failure = CustomException(CodeEnum.AGENT_NODE_EXECUTION_ERROR, err_msg='原供应商失败', cause_error='原帧')
        result = NodeRunResult(status=WorkflowNodeExecutionStatus.FAILED, error=failure,
                               node_id=node.node_id, alias_name='原工具', node_type='plugin')
        with self.assertRaises(CustomException) as actual:
            await template._handle_execution_result(result, Span())
        self.assertIs(failure, actual.exception)
        self.assertEqual(23700, actual.exception.code)
        self.assertEqual('Agent node execution failed(原供应商失败)', actual.exception.message)

    async def test_original_custom_return_preserves_actual_error_outputs_and_pool_values(self):
        node, context = self.context()
        failure = CustomException(CodeEnum.OPEN_AI_REQUEST_ERROR)
        result, retry = await RetryableErrorHandler().handle(failure, node, context, 1, Span())
        self.assertFalse(retry)
        self.assertEqual({'answer': '固定返回'}, result.outputs)
        self.assertEqual({'errorCode': 20380, 'errorMessage': 'External large model request failed'}, result.error_outputs)
        self.assertEqual(20380, context.variable_pool.get_variable(node.node_id, 'errorCode', Span()))
        context.callback.on_node_end.assert_awaited_once()

    async def test_original_failure_branch_only_returns_error_map(self):
        node, context = self.context(2)
        failure = CustomException(CodeEnum.AGENT_NODE_EXECUTION_ERROR, err_msg='失败')
        result, retry = await RetryableErrorHandler().handle(failure, node, context, 1, Span())
        self.assertFalse(retry)
        self.assertEqual({}, result.outputs)
        self.assertEqual(23700, result.error_outputs['errorCode'])
        self.assertEqual('Agent node execution failed(失败)', result.error_outputs['errorMessage'])

    async def test_original_retry_and_first_token_interrupt_are_distinct(self):
        node, context = self.context()
        failure = CustomException(CodeEnum.AGENT_NODE_EXECUTION_ERROR)
        self.assertEqual((None, True), await RetryableErrorHandler().handle(failure, node, context, 0, Span()))
        context.callback.on_node_end.assert_not_awaited()
        context.variable_pool.set_stream_node_has_sent_first_token(node.node_id)
        self.assertEqual((None, False), await RetryableErrorHandler().handle(failure, node, context, 0, Span()))
        context.callback.on_node_end.assert_awaited_once()
