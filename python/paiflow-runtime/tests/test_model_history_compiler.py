"""真实原History的纯进程算法；无模型调用。"""
import unittest
from worker.model_history_compiler import compile_history


class OriginalHistoryCompilerTest(unittest.TestCase):
    def request(self, kind='spark-llm', max_tokens=10000, rounds=1):
        return {'protocol': 'paiflow.history-semantics.v1', 'kind': kind,
                'history': [{'role': role, 'content': text, 'content_type': 'text'}
                            for role, text in [('user', '旧问一'), ('assistant', '旧答一'),
                                               ('user', '旧问二'), ('assistant', '旧答二')]],
                'messages': [{'role': 'system', 'content': '系统'}, {'role': 'user', 'content': '现在问'}],
                'maxTokens': max_tokens, 'rounds': rounds, 'source': 'openai', 'domain': 'fixed-model'}

    def test_llm_uses_original_rounds_and_retains_content_type(self):
        result = compile_history(self.request())['messages']
        self.assertEqual(result, [{'role': 'system', 'content': '系统'},
            {'role': 'user', 'content': '旧问二', 'content_type': 'text'},
            {'role': 'assistant', 'content': '旧答二', 'content_type': 'text'},
            {'role': 'user', 'content': '现在问'}])

    def test_llm_subtracts_current_system_and_user_before_original_token_cut(self):
        self.assertEqual(compile_history(self.request(max_tokens=1))['messages'],
                         [{'role': 'system', 'content': '系统'}, {'role': 'user', 'content': '现在问'}])

    def test_agent_filters_original_nontext_history_and_preserves_message_order(self):
        request = self.request('agent', rounds=3)
        request['messages'] = [{'role': 'user', 'content': '现在问'}]
        request['history'].insert(0, {'role': 'user', 'content': 'opaque-image', 'content_type': 'image'})
        result = compile_history(request)['messages']
        self.assertEqual([item['content'] for item in result], ['旧问一', '旧答一', '旧问二', '旧答二', '现在问'])
        self.assertTrue(all(set(item) == {'role', 'content'} for item in result))

    def test_unknown_or_unbounded_request_is_rejected(self):
        request = self.request();request['rounds'] = False
        with self.assertRaises(ValueError):compile_history(request)
        request = self.request();request['url'] = 'https://unbound.example'
        with self.assertRaises(ValueError):compile_history(request)
