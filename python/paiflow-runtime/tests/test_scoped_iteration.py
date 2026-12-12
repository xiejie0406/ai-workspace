"""固定V4嵌套图的预检；不把结构检查称为实际中心授权。"""
import copy
from types import SimpleNamespace
import unittest
from worker.errors import WorkerError
from worker.scoped_iteration import validate_assignment


def graph():
    def node(identifier, **params):
        return {'id': identifier, 'data': {'nodeParam': params, 'inputs': [], 'outputs': []}}
    nodes = [node('node-start::s'), node('iteration::outer', IterationStartNodeId='iteration-node-start::outer'),
             node('node-end::e'), node('iteration-node-start::outer'),
             node('iteration::inner', IterationStartNodeId='iteration-node-start::inner'),
             node('iteration-node-end::outer'), node('iteration-node-start::inner'),
             node('spark-llm::inside'), node('iteration-node-end::inner')]
    edges = [('node-start::s', 'iteration::outer'), ('iteration::outer', 'node-end::e'),
             ('iteration-node-start::outer', 'iteration::inner'), ('iteration::inner', 'iteration-node-end::outer'),
             ('iteration-node-start::inner', 'spark-llm::inside'), ('spark-llm::inside', 'iteration-node-end::inner')]
    return {'nodes': nodes, 'edges': [{'sourceNodeId': a, 'targetNodeId': b} for a, b in edges]}


class ScopedIterationTest(unittest.TestCase):
    def task(self, dsl=None):
        return SimpleNamespace(execution_codec='paiflow.execution.v4', dsl=dsl or graph())

    def test_nested_model_scope_uses_real_starts_without_changing_dsl(self):
        task = self.task()
        before = copy.deepcopy(task.dsl)
        self.assertTrue(validate_assignment(task))
        self.assertEqual(before, task.dsl)

    def test_display_parent_does_not_authorize_cross_scope_edges(self):
        task = self.task()
        for node in task.dsl['nodes']:
            node['parentId'] = 'iteration::forged'
        self.assertTrue(validate_assignment(task))
        task.dsl['edges'].append({'sourceNodeId': 'node-start::s', 'targetNodeId': 'iteration-node-start::inner'})
        self.assertRaises(WorkerError, validate_assignment, task)

    def test_future_inner_source_cannot_escape_to_parent_container(self):
        task = self.task()
        task.dsl['nodes'][7]['data']['outputs'] = [{'name': 'answer', 'schema': {'type': 'string'}}]
        task.dsl['nodes'][4]['data']['inputs'] = [{'name': 'value', 'schema': {'type': 'string', 'value': {
            'type': 'ref', 'content': {'nodeId': 'spark-llm::inside', 'name': 'answer'}}}}]
        self.assertRaises(WorkerError, validate_assignment, task)

    def test_legacy_codec_still_uses_old_single_level_admission_and_retry_is_not_invented(self):
        task = self.task()
        task.execution_codec = 'paiflow.execution.v2'
        self.assertFalse(validate_assignment(task))
        task.execution_codec = 'paiflow.execution.v4'
        task.dsl['nodes'][7]['data']['retryConfig'] = {'shouldRetry': True}
        self.assertRaises(WorkerError, validate_assignment, task)
