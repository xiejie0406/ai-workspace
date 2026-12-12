"""真实原factory/prompt/Cot解析私有重放，无HTTP供应商/数据库。"""
import asyncio
import copy
import json
from pathlib import Path
import subprocess
import sys
import unittest
from worker.agent_replay_compiler import replay, digest, Tape, NextCapability, ReplayInvalid, no_effects


def sample():
    return {'protocol': 'paiflow.agent-replay.v1', 'payload': {
        'model_config': {'domain': 'fixed-model'}, 'instruction': {'reasoning': 'think', 'answer': 'answer'},
        'plugin': {'tools': [], 'mcp_server_ids': [], 'mcp_server_urls': [], 'workflow_ids': [], 'knowledge': []},
        'messages': [{'role': 'user', 'content': 'hello'}], 'stream': True, 'max_loop_count': 2},
        'resources': {'agent': {'dependencySelections': {}}},
        'context': {'agentResourceId': 'agent', 'runId': 'run', 'operationId': 'operation', 'outputIdentifiers': ['customAnswer', 'REASONING_CONTENT']},
        'modelResourceId': 'model', 'fixedClockEpoch': 1700000000, 'transcript': []}


def model_result(content):
    return {'frames': [{'id': 'actual', 'object': 'chat.completion.chunk', 'created': 1700000000,
        'model': 'fixed-model', 'choices': [{'index': 0, 'delta': {'content': content}, 'finish_reason': 'stop'}],
        'usage': {'prompt_tokens': 3, 'completion_tokens': 4, 'total_tokens': 7}}]}


def append(document, decision, result):
    document['transcript'].append({key: decision[key] for key in ('kind', 'resourceId', 'requestHash')} | {'result': result})


class AgentReplayCompilerTest(unittest.TestCase):
    def run_replay(self, document):
        return asyncio.run(replay(document))

    def test_real_original_prompt_clock_and_completed_output(self):
        document = sample()
        first = self.run_replay(document)
        self.assertEqual(first['next']['kind'], 'MODEL')
        self.assertIn('2023-11-14 22:13:20', first['next']['request']['messages'][0]['content'])
        self.assertEqual(first, self.run_replay(document))
        append(document, first['next'], model_result('actual answer'))
        completed = self.run_replay(document)
        self.assertEqual(completed['state'], 'COMPLETE')
        self.assertTrue(any(frame['choices'][0]['delta'].get('content') == 'actual answer' for frame in completed['frames']))
        self.assertEqual(completed['outputs'], {'customAnswer': 'actual answer', 'REASONING_CONTENT': ''})

    def test_wrong_actual_model_request_hash_and_unused_receipt_rejected(self):
        document = sample()
        first = self.run_replay(document)
        append(document, first['next'], model_result('answer'))
        document['transcript'][0]['requestHash'] = 'f' * 64
        with self.assertRaises(ReplayInvalid):
            self.run_replay(document)
        document = sample()
        append(document, first['next'], model_result('answer'))
        document['transcript'].append(copy.deepcopy(document['transcript'][0]))
        with self.assertRaises(ValueError):
            self.run_replay(document)

    def test_original_cot_parses_selected_mcp_action_without_worker_action(self):
        document = sample()
        document['payload']['plugin']['mcp_server_ids'] = ['server']
        document['resources']['agent']['dependencySelections']['mcp:server'] = 'mcp'
        document['resources']['mcp'] = {'legacyServerId': 'server', 'tools': [
            {'name': 'lookup', 'description': 'search', 'inputSchema': {'type': 'object', 'properties': {'query': {'type': 'string'}}}}]}
        first = self.run_replay(document)
        append(document, first['next'], model_result('Thought: need lookup\nAction: lookup\nAction Input: {"query":"derived"}'))
        second = self.run_replay(document)
        self.assertEqual(second['next']['kind'], 'MCP')
        self.assertEqual(second['next']['request']['tool_args'], {'query': 'derived'})
        self.assertEqual(second['next']['request']['sid'], 'run')
        append(document, second['next'], {'code': 0, 'data': {'content': [{'type': 'text', 'text': 'actual MCP receipt'}]}})
        next_model = self.run_replay(document)
        self.assertEqual(next_model['next']['kind'], 'MODEL')
        self.assertIn('actual MCP receipt', json.dumps(next_model['next']['request']['messages']))

    def test_real_original_tool_cot_and_process_runner_use_only_persisted_receipts(self):
        document = sample()
        document['payload']['plugin']['tools'] = [{'tool_id': 'plugin', 'version': 'V1.0'}]
        document['resources']['agent']['dependencySelections']['tool:plugin:V1.0'] = 'tool'
        document['resources']['tool'] = {'pluginId': 'plugin', 'legacyVersion': 'V1.0', 'operationId': 'lookup',
            'openApiSchema': {'openapi': '3.0.0', 'paths': {'/lookup': {'get': {'operationId': 'lookup', 'description': 'search',
            'parameters': [{'in': 'query', 'name': 'query', 'schema': {'type': 'string', 'x-from': 0}}]}}}}}
        first = self.run_replay(document)
        append(document, first['next'], model_result('Thought: lookup\nAction: lookup\nAction Input: {"query":"trusted-model-argument"}'))
        tool = self.run_replay(document)
        self.assertEqual(tool['next']['kind'], 'TOOL')
        import base64
        encoded = tool['next']['request']['legacyPayload']['payload']['message']['query']
        self.assertEqual(json.loads(base64.b64decode(encoded)), {'query': 'trusted-model-argument'})
        append(document, tool['next'], {'header': {'code': 0}, 'payload': {'text': {'text': '{"answer":"actual-tool-receipt"}'}}})
        second = self.run_replay(document)
        self.assertIn('actual-tool-receipt', json.dumps(second['next']['request']['messages']))
        append(document, second['next'], model_result('Thought: complete\nFinal Answer: use observation'))
        process = self.run_replay(document)
        self.assertEqual(process['next']['kind'], 'MODEL')
        self.assertIn('actual-tool-receipt', json.dumps(process['next']['request']['messages']))
        append(document, process['next'], model_result('synthesized final answer'))
        completed = self.run_replay(document)
        self.assertEqual(completed['state'], 'COMPLETE')
        self.assertEqual(completed['outputs']['customAnswer'], 'synthesized final answer')
        self.assertIn('actual-tool-receipt', completed['outputs']['REASONING_CONTENT'])

    def test_original_knowledge_first_callback_then_actual_document_background(self):
        document = sample()
        groups, docs = ['paiflow-space-42-repo-1'], ['document-a']
        document['payload']['plugin']['knowledge'] = [{'name': 'knowledge', 'description': 'fixed', 'repo_type': 2,
            'top_k': 3, 'match': {'repo_ids': groups, 'doc_ids': docs}}]
        document['resources']['agent']['dependencySelections']['knowledge:0'] = 'knowledge'
        document['resources']['knowledge'] = {'provider': 'CBG-RAG', 'repoIds': groups, 'docIds': docs}
        first = self.run_replay(document)
        self.assertEqual(first['next']['kind'], 'KNOWLEDGE')
        append(document, first['next'], {'code': 0, 'data': {'results': [{'docId': 'document-a', 'title': 'source', 'content': 'actual document background'}]}})
        model = self.run_replay(document)
        self.assertEqual(model['next']['kind'], 'MODEL')
        self.assertIn('actual document background', json.dumps(model['next']['request']['messages']))

    def test_network_and_child_process_disabled_in_replay_scope(self):
        import socket
        with no_effects(1700000000):
            with self.assertRaises(RuntimeError):
                socket.getaddrinfo('example.invalid', 443)
            with self.assertRaises(RuntimeError):
                subprocess.Popen([sys.executable, '-V'])

    def test_private_canonical_preserves_float_and_supplementary_plane_keys(self):
        tape = Tape([])
        with self.assertRaises(NextCapability) as caught:
            tape.call('TOOL', 'tool', {'actionInput': {'value': 0.0000001, '\U00010000': 1, '\ue000': 2}})
        decision = caught.exception.decision
        self.assertEqual(digest(decision['request']), decision['requestHash'])
        self.assertEqual(json.loads(decision['requestCanonical']), decision['request'])

    def test_fixed_isolated_file_entrypoint_and_private_invalid_error(self):
        entry = Path(__file__).resolve().parents[1] / 'worker' / 'agent_replay_compiler.py'
        result = subprocess.run([sys.executable, '-I', '-X', 'utf8', str(entry)],
            input=json.dumps(sample()).encode(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(json.loads(result.stdout)['state'], 'NEXT')
        document = sample()
        append(document, json.loads(result.stdout)['next'], model_result('persisted answer'))
        completed = subprocess.run([sys.executable, '-I', '-X', 'utf8', str(entry)],
            input=json.dumps(document).encode(), stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
        self.assertEqual(completed.returncode, 0, completed.stderr)
        self.assertEqual(json.loads(completed.stdout)['outputs']['customAnswer'], 'persisted answer')
        self.assertEqual(json.loads(completed.stdout)['frames'][-1]['choices'][0]['finish_reason'], 'stop')
        bad = subprocess.run([sys.executable, '-I', '-X', 'utf8', str(entry)],
            input=b'{"secret":"not-reflected"}', stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
        self.assertEqual(bad.returncode, 2)
        self.assertNotIn(b'not-reflected', bad.stdout + bad.stderr)


if __name__ == '__main__':
    unittest.main()
