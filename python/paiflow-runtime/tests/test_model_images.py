"""原Spark图片消息先行，Worker只传固定中心引用，不下载URL或持有图片字节。"""
import unittest
from tests.test_controlled_nodes import model_raw, ModelCenter, spark_frame
from tests.test_original_engine import output, ref
from tests.test_worker import refresh_test_canonical
from worker.engine_adapter import create_task_runner


class OriginalImageNodeTest(unittest.IsolatedAsyncioTestCase):
    def sample(self, reference):
        raw = model_raw(node_params={'domain': 'image', 'multiMode': True})
        raw['resourceSnapshots']['model-1']['modelName'] = 'image'
        raw['input']['image'] = reference
        raw['dsl']['nodes'][0]['data']['outputs'].append(output('image'))
        raw['dsl']['nodes'][1]['data']['inputs'].append(ref('SYSTEM_IMAGE', 'node-start::s', 'image'))
        refresh_test_canonical(raw)
        return raw

    async def test_original_message_order_is_preserved_with_center_reference_instead_of_worker_base64(self):
        reference = 'paiflow-file:12345678-1234-1234-1234-123456789abc'
        raw = self.sample(reference);center = ModelCenter(raw, [spark_frame('看到了原图')])
        await create_task_runner(center, heartbeat_seconds=.02).run(raw)
        result = center.results[-1]
        self.assertEqual(result['state'], 'COMPLETED', result)
        messages = center.operations[0][5]['messages']
        self.assertEqual(messages[0], {'role': 'user', 'content': reference, 'content_type': 'image'})
        self.assertEqual([message['role'] for message in messages], ['user', 'system', 'user'])
        self.assertEqual(result['output']['outputs'], {'answer': '看到了原图'})

    async def test_arbitrary_url_is_rejected_before_any_model_dispatch(self):
        raw = self.sample('https://must-not-download.invalid/private.png');center = ModelCenter(raw, [spark_frame('不能用')])
        await create_task_runner(center, heartbeat_seconds=.02).run(raw)
        self.assertEqual(center.results[-1]['state'], 'FAILED', center.results[-1])
        self.assertEqual(center.operations, [])

    async def test_original_empty_image_keeps_text_request(self):
        raw = self.sample('');center = ModelCenter(raw, [spark_frame('原文本答')])
        await create_task_runner(center, heartbeat_seconds=.02).run(raw)
        self.assertEqual(center.results[-1]['state'], 'COMPLETED', center.results[-1])
        self.assertEqual([message['role'] for message in center.operations[0][5]['messages']], ['system', 'user'])
