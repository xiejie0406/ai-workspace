"""原Factory经实际CenterClient的V4历史/图片消息边界；仅隔离HTTP回执。"""
import asyncio
import copy
import json
import unittest
from tests.test_controlled_nodes import model_raw, spark_frame, openai_frame
from tests.test_model_v4 import V4HttpCenter, V4HttpTransport, v4
from tests.test_python_history_consumer import CONTEXT, payload, snapshot_hash
from tests import test_model_images as image_cases
from worker.center_client import CenterClient
from worker.engine_adapter import create_task_runner
from worker.model_contract import json_bytes


class HistoryTransport(V4HttpTransport):
    async def request(self, method, url, headers, encoded, timeout, max_response_bytes):
        if url.endswith('/history/python/read'):
            ack = payload(self.center.raw)
            records = [{'role': 'user', 'content': '已保存旧问', 'content_type': 'text'},
                       {'role': 'assistant', 'content': '已保存旧答', 'content_type': 'text'}]
            ack['historyV2'] = copy.deepcopy(records)
            ack['snapshot']['historyV2'] = copy.deepcopy(records)
            ack['historyHash'] = snapshot_hash(ack['snapshot'])
            return 200, json_bytes({'code': 200, 'data': ack})
        status, packet = await super().request(method, url, headers, encoded, timeout, max_response_bytes)
        if url.endswith('/lease/verify'):
            body = json.loads(packet)
            body['data']['executionContext'] = copy.deepcopy(CONTEXT)
            packet = json_bytes(body)
        return status, packet


class HistoryHttpCenter(V4HttpCenter):
    def __init__(self, raw, groups):
        super().__init__(raw, groups)
        self.transport = HistoryTransport(self)
        self.client = CenterClient('https://center.invalid', 'offline-service-identity', transport=self.transport)

    async def read_python_history(self, *args):
        return await self.client.read_python_history(*args)


class ModelV4HistoryHttpTest(unittest.IsolatedAsyncioTestCase):
    async def test_original_spark_v2_history_passes_actual_transport_with_text_type(self):
        await self.history('xinghuo')

    async def test_original_openai_v2_history_passes_actual_transport_with_assistant_role(self):
        await self.history('openai')

    async def history(self, source):
        raw = model_raw(source=source, node_params={'enableChatHistoryV2': {'isEnabled': True, 'rounds': 1}, 'maxTokens': 10000})
        raw['workflowVersionId'] = '51'
        raw = v4(raw)
        frame = spark_frame('实际HTTP答') if source == 'xinghuo' else openai_frame('实际HTTP答')
        center = HistoryHttpCenter(raw, [[frame]])
        await asyncio.wait_for(create_task_runner(center, heartbeat_seconds=.02).run(raw), 8)
        self.assertEqual(center.results[-1]['state'], 'COMPLETED', center.results[-1])
        messages = center.operations[0][5]['messages']
        self.assertIn('assistant', [message['role'] for message in messages])
        self.assertEqual(messages[1]['content'], '已保存旧问')

    async def test_original_image_message_passes_actual_v4_transport_without_inline_bytes(self):
        reference = 'paiflow-file:12345678-1234-1234-1234-123456789abc'
        raw = v4(image_cases.OriginalImageNodeTest().sample(reference))
        center = V4HttpCenter(raw, [[spark_frame('HTTP图片答')]])
        await asyncio.wait_for(create_task_runner(center, heartbeat_seconds=.02).run(raw), 8)
        self.assertEqual(center.results[-1]['state'], 'COMPLETED', center.results[-1])
        self.assertEqual(center.operations[0][5]['messages'][0], {'role': 'user', 'content': reference, 'content_type': 'image'})
