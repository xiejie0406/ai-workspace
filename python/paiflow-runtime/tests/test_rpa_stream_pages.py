"""真实原RPANode读取中心已确认的分页帧；不调用物理机器人。"""
import asyncio
import copy
import unittest

from worker.engine_adapter import create_task_runner
from tests.test_remaining_nodes import capability_raw, CapabilityCenter


class TerminalPageCenter(CapabilityCenter):
    page_size = 64

    async def legacy_frames(self, *args):
        self.frame_calls.append(args)
        after = args[-2]
        frames = copy.deepcopy(self.frames[after:after + self.page_size])
        result = {**self.binding(), "frames": frames, "nextCursor": after + len(frames),
                  "done": after + len(frames) == len(self.frames),
                  "state": "FAILED" if self.failure_kind else "COMPLETED"}
        if self.failure_kind:
            result["failureKind"] = self.failure_kind
        return result


class RpaOriginalStreamPagesTest(unittest.IsolatedAsyncioTestCase):
    @classmethod
    def setUpClass(cls):
        # 初始化原SDK不属于节点执行的8秒预算。
        from workflow.engine import dsl_engine
        from workflow.engine.callbacks import callback_handler
        super().setUpClass()

    async def execute(self, center):
        await asyncio.wait_for(create_task_runner(center, heartbeat_seconds=.02).run(center.raw), 8)
        return center.results[-1]

    async def test_completed_job_keeps_true_terminal_state_across_multiple_pages(self):
        center = TerminalPageCenter(capability_raw("rpa"))
        center.frames = [{"code": 0, "message": "原进度", "data": {"answer": str(index)}} for index in range(70)]
        result = await self.execute(center)
        self.assertEqual(result["state"], "COMPLETED", result)
        self.assertEqual(result["output"]["outputs"], {"answer": "69"})
        self.assertEqual([args[-2] for args in center.frame_calls], [0, 64])
        self.assertEqual(center.cancel_calls, [])

    async def test_original_numeric_code_coercion_is_preserved(self):
        for code in ("0.0", False, 0.0):
            with self.subTest(code=code):
                center = TerminalPageCenter(capability_raw("rpa"))
                center.frames = [{"code": code, "message": "原输出", "data": {"answer": "原输出"}}]
                result = await self.execute(center)
                self.assertEqual(result["state"], "COMPLETED", result)
                self.assertEqual(result["output"]["outputs"], {"answer": "原输出"})
                self.assertEqual(center.cancel_calls, [])

    async def test_original_variable_pool_rejects_wrong_type_without_plugin_defaults(self):
        center = TerminalPageCenter(capability_raw("rpa"))
        center.frames = [{"code": 0, "message": "原输出", "data": {"answer": 7}}]
        result = await self.execute(center)
        self.assertEqual(result["state"], "FAILED", result)
        failed = [event for event in center.events if event["eventType"] == "node.failed"]
        from workflow.exception.errors.err_code import CodeEnum
        self.assertEqual(failed[-1]["payload"]["legacyFrame"]["code"], CodeEnum.VARIABLE_POOL_SET_PARAMETER_ERROR.code)
        self.assertEqual(center.cancel_calls, [])

    async def test_failed_job_delivers_success_prefix_then_original_error_without_fake_cancel(self):
        center = TerminalPageCenter(capability_raw("rpa"))
        center.page_size = 1
        center.failure_kind = "provider"
        center.frames.append({"code": 1003, "message": "原机器人失败", "data": {}})
        result = await self.execute(center)
        self.assertEqual(result["state"], "FAILED", result)
        self.assertEqual(len(center.frame_calls), 3)
        self.assertEqual(center.cancel_calls, [])
        failed = [event for event in center.events if event["eventType"] == "node.failed"]
        from workflow.exception.errors.err_code import CodeEnum
        self.assertEqual(failed[-1]["payload"]["legacyFrame"]["code"], CodeEnum.RPA_REQUEST_ERROR.code)

    async def test_empty_terminal_prefix_cannot_poll_forever_or_finish_successfully(self):
        class Broken(TerminalPageCenter):
            async def legacy_frames(self, *args):
                return {**self.binding(), "frames": [], "nextCursor": 0, "done": False, "state": "COMPLETED"}
        center = Broken(capability_raw("rpa"))
        result = await self.execute(center)
        self.assertEqual(result["state"], "FAILED", result)
        self.assertEqual(len(center.cancel_calls), 1)

    async def test_unconfirmed_error_prefix_does_not_claim_physical_stop(self):
        center = TerminalPageCenter(capability_raw("rpa"))
        center.failure_kind = "provider"
        center.page_size = 1
        center.stop_confirmed = False
        center.frames = [{"code": 1003, "message": "错误尚未获远端结束确认", "data": {}},
                         {"code": 1003, "message": "终帧", "data": {}}]
        result = await self.execute(center)
        self.assertEqual(result["state"], "EFFECT_UNKNOWN", result)
        self.assertEqual(len(center.cancel_calls), 1)
