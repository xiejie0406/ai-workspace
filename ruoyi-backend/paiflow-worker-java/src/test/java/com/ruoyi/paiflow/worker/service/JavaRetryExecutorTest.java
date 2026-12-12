package com.ruoyi.paiflow.worker.service;
import com.iflytek.astron.workflow.engine.VariablePool;
import com.iflytek.astron.workflow.engine.constants.*;
import com.iflytek.astron.workflow.engine.domain.*;
import com.iflytek.astron.workflow.engine.domain.chain.*;
import com.iflytek.astron.workflow.engine.node.AbstractNodeExecutor;
import com.iflytek.astron.workflow.engine.node.callback.WorkflowMsgCallback;
import com.ruoyi.paiflow.worker.adapter.CenterClient;
import com.ruoyi.paiflow.worker.domain.WorkerProtocol.*;
import org.junit.jupiter.api.Test;
import java.time.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JavaRetryExecutorTest {
 private ExecutionScope scope(){var scope=new ExecutionScope(mock(CenterClient.class),new Assignment("paiflow.worker.v1","r","v","0".repeat(64),"","java",Map.of(),Map.of(),1,"l",Instant.now().plusSeconds(30),new EffectPolicy("read_only",List.of(),null),Map.of(),0),Clock.systemUTC());scope.bind();return scope;}
 private NodeState state(boolean retry,int count,int strategy){var n=new Node();n.init();n.setId("plugin::n");var d=new NodeData();d.setNodeMeta(new NodeMeta("plugin","工具"));d.setRetryConfig(new RetryConfig(retry,count,strategy,null,Map.of("answer","fallback"),0,0f));n.setData(d);return new NodeState(n,new VariablePool(),mock(WorkflowMsgCallback.class));}
 private static final class Executor extends AbstractNodeExecutor {int failures,calls;WorkerException fatal;final List<Integer> ordinals=new ArrayList<>();Executor(int failures){this.failures=failures;}public NodeTypeEnum getNodeType(){return NodeTypeEnum.PLUGIN;}protected NodeRunResult executeNode(NodeState s,Map<String,Object> inputs){calls++;ordinals.add(JavaNodeAttemptScope.ordinal(s.node().getId()));if(fatal!=null)throw fatal;if(calls<=failures)throw new IllegalStateException("本地无外部效果失败");var r=new NodeRunResult();r.setInputs(inputs);r.setOutputs(Map.of("answer","real"));r.setStatus(NodeExecStatusEnum.SUCCESS);return r;}}
 @Test void actualExecutorUsesTotalRetriesPlusOneWithoutIntermediateFallback(){try(var scope=scope()){var state=state(true,2,1);var executor=new Executor(2);var result=executor.execute(state);assertEquals(NodeExecStatusEnum.SUCCESS,result.getStatus());assertEquals(List.of(0,1,2),executor.ordinals);assertEquals("real",state.variablePool().get("plugin::n","answer"));verify(state.callback(),times(1)).onNodeEnd(eq("plugin::n"),anyString(),any());}}
 @Test void exhaustedCodeStrategyWritesOnlyFinalConfiguredOutput(){try(var scope=scope()){var state=state(true,1,1);var executor=new Executor(10);var result=executor.execute(state);assertEquals(2,executor.calls);assertEquals(NodeExecStatusEnum.ERR_CODE_MSG,result.getStatus());assertEquals("fallback",state.variablePool().get("plugin::n","answer"));verify(state.callback(),times(1)).onNodeEnd(eq("plugin::n"),anyString(),same(result));}}
 @Test void disabledRetryStillUsesOriginalFailureBranchWithoutNormalPoolFallback(){try(var scope=scope()){var state=state(false,5,2);var executor=new Executor(10);var result=executor.execute(state);assertEquals(1,executor.calls);assertEquals(NodeExecStatusEnum.ERR_FAIL_CONDITION,result.getStatus());assertEquals(Map.of("answer","fallback"),result.getErrorOutputs());assertNull(state.variablePool().get("plugin::n","answer"));}}
 @Test void unknownEffectsNeverRetryOrWriteCustomOutput(){try(var scope=scope()){var state=state(true,5,1);var executor=new Executor(10);executor.fatal=new WorkerException("EFFECT_UNKNOWN","未知结果");assertSame(executor.fatal,assertThrows(WorkerException.class,()->executor.execute(state)));assertEquals(1,executor.calls);assertNull(state.variablePool().get("plugin::n","answer"));verify(state.callback(),never()).onNodeEnd(any(),any(),any());}}
}
