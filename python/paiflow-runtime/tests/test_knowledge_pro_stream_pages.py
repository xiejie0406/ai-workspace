"""真实原专业知识消费者读取中心确认的分页帧；不连接知识服务。"""
import asyncio
import unittest
from worker.engine_adapter import create_task_runner
from tests.test_remaining_nodes import capability_raw
from tests.test_rpa_stream_pages import TerminalPageCenter

class KnowledgeProOriginalPagesTest(unittest.IsolatedAsyncioTestCase):
    @classmethod
    def setUpClass(cls):
        from workflow.engine import dsl_engine
        super().setUpClass()

    async def execute(self, center):
        await asyncio.wait_for(create_task_runner(center, heartbeat_seconds=.02).run(center.raw), 8)
        return center.results[-1]

    async def test_original_zero_float_and_false_are_not_provider_errors(self):
        for code in (0.0, False):
            with self.subTest(code=code):
                center = TerminalPageCenter(capability_raw("knowledge-pro-base"))
                center.frames = [{"code": code, "data": {"content": "原答"}}, "[DONE]"]
                center.page_size = 1
                result = await self.execute(center)
                self.assertEqual(result["state"], "COMPLETED", result)
                self.assertEqual(result["output"]["outputs"], {"output": "原答", "result": []})
                self.assertEqual(center.cancel_calls, [])

    async def test_done_only_proves_original_empty_answer(self):
        center = TerminalPageCenter(capability_raw("knowledge-pro-base"))
        center.frames = ["[DONE]"]
        result = await self.execute(center)
        self.assertEqual(result["state"], "COMPLETED", result)
        self.assertEqual(result["output"]["outputs"], {"output": "", "result": []})

    async def test_original_unknown_content_type_is_ignored_and_metadata_reset(self):
        center = TerminalPageCenter(capability_raw("knowledge-pro-base"))
        center.frames = [{"data": {"content_type": "knowledge_metadata", "content": ["原来源"]}},
                         {"data": {"content_type": "original-extension", "content": 7}}, "[DONE]"]
        result = await self.execute(center)
        self.assertEqual(result["state"], "COMPLETED", result)
        self.assertEqual(result["output"]["outputs"]["result"], [])

    async def test_string_zero_remains_original_nonzero_error(self):
        center = TerminalPageCenter(capability_raw("knowledge-pro-base"))
        center.frames = [{"code": "0", "message": "原字符串错误", "data": {}}]
        center.failure_kind = "provider"
        result = await self.execute(center)
        self.assertEqual(result["state"], "FAILED", result)
        self.assertEqual(center.cancel_calls, [])
