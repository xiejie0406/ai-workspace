"""纯失败投影实际复用原VariablePool/NodeExecutionTemplate，不调用模型或工具。"""
import unittest
from worker.node_failure_compiler import compile_node_failure


class NodeFailureCompilerTest(unittest.TestCase):
    def document(self, output):
        return {'protocol': 'paiflow.node-failure-semantics.v1', 'node': {
            'id': 'spark-llm::fixed', 'data': {'nodeMeta': {'nodeType': 'spark-llm', 'aliasName': '原模型'},
                'nodeParam': {}, 'inputs': [], 'outputs': [
                    {'name': 'answer', 'schema': {'type': 'integer'}, 'required': True}]}}, 'outputs': output}

    def test_actual_original_schema_failure_keeps_20601_and_original_detail(self):
        output = compile_node_failure(self.document({'answer': '不是整数'}))
        self.assertEqual('COMPLETE', output['state'])
        failure = output['failure']
        self.assertEqual(20601, failure['code'])
        self.assertTrue(failure['message'].startswith('Variable system parameter setting failed(Node name: spark-llm::fixed, error message: '))
        self.assertIn("['properties', 'answer', 'type']", failure['message'])
        self.assertIn('integer', failure['message'])
        self.assertIn('str', failure['message'])
        self.assertIsNone(failure['cause'])

    def test_actual_original_valid_value_never_becomes_failure(self):
        self.assertIsNone(compile_node_failure(self.document({'answer': 7}))['failure'])

    def test_no_worker_assertion_can_be_added_to_pure_request(self):
        document = self.document({'answer': 7})
        document['failure'] = {'code': 1, 'message': '伪造失败'}
        with self.assertRaises(ValueError):
            compile_node_failure(document)
