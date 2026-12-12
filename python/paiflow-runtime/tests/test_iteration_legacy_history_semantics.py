"""原迭代内部历史金样：真实IterationNode与VariablePool，无模型和外部历史服务。"""
import copy
import unittest
from types import SimpleNamespace
from unittest.mock import patch

from workflow.engine.entities.variable_pool import VariablePool
from workflow.engine.entities.workflow_dsl import Node
from workflow.engine.nodes.iteration.iteration_node import IterationNode


class IterationLegacyHistoryTest(unittest.IsolatedAsyncioTestCase):
    def pool(self):
        nodes = [Node.model_validate({'id': identifier, 'data': {
            'nodeMeta': {'nodeType': identifier.split('::')[0], 'aliasName': identifier},
            'nodeParam': {}, 'inputs': [], 'outputs': []}})
            for identifier in ['iteration::outer', 'iteration::nested', 'spark-llm::inner']]
        pool = VariablePool(nodes)
        pool.add_history([
            {'nodeID': 'spark-llm::inner', 'chat_history': [
                {'role': 'user', 'content': '原节点旧问'},
                {'role': 'assistant', 'content': '原节点旧答'}]},
            {'nodeID': 'iteration::outer', 'chat_history': [
                {'role': 'user', 'content': '容器消息不替换内部节点'}]}])
        return pool

    async def batch(self, outer, temporary, container='iteration::outer'):
        observed = {}
        engine = SimpleNamespace(engine_ctx=SimpleNamespace(node_run_status={}))

        async def run(**kwargs):
            observed['passed'] = kwargs['history']
            # 原DSL._handle_variable_pool的历史写入方法；保留实际VariablePool实现。
            engine.engine_ctx.variable_pool.add_history(kwargs['history'])
            observed['messages'] = [item.content for item in
                engine.engine_ctx.variable_pool.get_history('spark-llm::inner')]
            return SimpleNamespace(outputs={})

        engine.async_run = run
        node = IterationNode.model_construct(node_id=container, input_identifier=['items'])
        with patch.object(IterationNode, '_init_iteration_node', return_value=None):
            await node._process_single_batch('本轮输入', temporary, {}, None,
                                            engine, outer, None, None)
        return observed, engine.engine_ctx.variable_pool

    async def test_actual_container_message_does_not_replace_inner_node_frozen_history(self):
        outer = self.pool()
        observed, _ = await self.batch(outer, copy.deepcopy(outer))
        self.assertEqual(['原节点旧问', '原节点旧答'], observed['messages'])
        self.assertEqual('容器消息不替换内部节点', observed['passed'][0]['content'])
        self.assertNotIn('nodeID', observed['passed'][0])

    async def test_each_batch_uses_fresh_original_frozen_node_window(self):
        outer = self.pool()
        temporary = copy.deepcopy(outer)
        _, first = await self.batch(outer, temporary)
        first.history_mapping['spark-llm::inner'][0]['content'] = '上一轮局部改动'
        second, _ = await self.batch(outer, temporary)
        self.assertEqual(['原节点旧问', '原节点旧答'], second['messages'])
        self.assertEqual('原节点旧问', outer.get_history('spark-llm::inner')[0].content)

    async def test_nested_original_batch_keeps_the_same_named_node_mapping(self):
        outer = self.pool()
        _, inner = await self.batch(outer, copy.deepcopy(outer))
        observed, _ = await self.batch(inner, copy.deepcopy(inner), 'iteration::nested')
        self.assertEqual(['原节点旧问', '原节点旧答'], observed['messages'])
        self.assertEqual([], observed['passed'])
