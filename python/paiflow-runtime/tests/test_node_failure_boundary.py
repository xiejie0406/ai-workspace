"""原节点受控异常只由同次已停中心事实转换。"""
import copy
import unittest
from worker.node_failure import check_node_failure, original_node_failure
from worker.errors import WorkerError
from worker.model_contract import check_frames
from tests.test_controlled_nodes import model_raw
from tests.test_model_contract import page, binding


class NodeFailureBoundaryTest(unittest.TestCase):
    def ack(self):
        raw = model_raw(source="openai")
        result = page(raw, state="FAILED", operation_state="FAILED", frames=[], last=0, finish=None, failure="transport")
        result.update(stopped=True, proofId="closed-transport:fixture", nodeFailure={"code": 20380, "message": "LLM failed", "cause": None})
        return raw, result

    def test_known_stopped_failure_keeps_original_exception_and_null_cause(self):
        raw, ack = self.ack()
        check_frames(ack, binding(raw), 0)
        error = original_node_failure(check_node_failure(ack, "operationState"))
        self.assertEqual(error.code, 20380)
        self.assertEqual(error.message, "LLM failed")
        self.assertEqual(str(error), "20380: LLM failed")
        ack["nodeFailure"]["cause"] = ""
        self.assertEqual(str(original_node_failure(check_node_failure(ack, "operationState"))), "20380: LLM failed()")

    def test_unknown_unstopped_or_unbounded_material_never_becomes_original_failure(self):
        _, ack = self.ack()
        changes = ({"stopped": False}, {"proofId": None}, {"state": "EFFECT_UNKNOWN"}, {"failureKind": "authorization"}, {"failureKind": "cancelled"}, {"failureKind": "budget"},
                   {"nodeFailure": {"code": True, "message": "bad"}}, {"nodeFailure": {"code": 1, "message": "x", "secret": "bad"}})
        for change in changes:
            with self.subTest(change=change), self.assertRaises(WorkerError):
                check_node_failure({**copy.deepcopy(ack), **change})

    def test_positive_ordinal_exact_binding_and_prior_zero_shape_stay_separate(self):
        raw, ack = self.ack()
        ack["nodeAttempt"] = 1
        check_frames(ack, {**binding(raw), "nodeAttempt": 1}, 0)
        with self.assertRaises(WorkerError):
            check_frames(ack, binding(raw), 0)
        with self.assertRaises(WorkerError):
            check_frames(ack, {**binding(raw), "nodeAttempt": 2}, 0)


class ModelBridgeStoppedFailureTest(unittest.IsolatedAsyncioTestCase):
    async def test_real_model_bridge_delivers_prefix_then_original_exception_without_sticky_failure(self):
        from types import SimpleNamespace
        from worker.model_bridge import _BoundModel, CenterOpenAIChatAI
        from worker.task_runner import Assignment, RunContext, CURRENT_CONTEXT
        from workflow.exception.e import CustomException
        from tests.test_controlled_nodes import ModelCenter, openai_frame
        from tests.test_model_contract import parameters
        raw = model_raw(source="openai")
        supplied = [openai_frame("real partial prefix", status=None)]
        class StoppedCenter(ModelCenter):
            async def operation_frames(self, *args):
                return {**binding(raw), "state": "FAILED", "operationState": "FAILED", "frames": supplied,
                        "nextCursor": 1, "lastSeq": 1, "finishSeq": None, "done": True,
                        "failureKind": "transport", "stopped": True, "proofId": "closed-transport:fixture",
                        "nodeFailure": {"code": 20380, "message": "LLM failed", "cause": None}}
        centre = StoppedCenter(raw, supplied)
        context = RunContext(centre, Assignment.parse(raw), None)
        token = CURRENT_CONTEXT.set(context)
        model = CenterOpenAIChatAI.model_construct(node_id="spark-llm::model", resource_id="model-1", provider="openai", model_name="model-fixture")
        seen = []
        try:
            with self.assertRaises(CustomException) as caught:
                async for value in _BoundModel._frames(model, parameters()):
                    seen.append(value)
            self.assertEqual(caught.exception.code, 20380)
            self.assertEqual(len(seen), 1)
            self.assertIsNone(context.boundary_failure)
        finally:
            CURRENT_CONTEXT.reset(token)
