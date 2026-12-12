package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ToolAgentSharedBudgetTest {
 @Test void ordinaryToolRetainsOriginalBudgetSourceAndActualControlledAgentAddsSameResourceReservations(){var service=new ToolOperationService(mock(ToolMapper.class),mock(RunMapper.class),mock(SpaceMapper.class),mock(RunLeaseService.class),mock(ToolRuntimeCatalog.class));var steps=mock(AgentStepMapper.class);service.useAgentSteps(steps);assertEquals(0,service.agentCalls("run","tool",JSONObject.of("resourceSnapshots",new JSONObject())));verifyNoInteractions(steps);var controlled=JSONObject.of("resourceSnapshots",JSONObject.of("agent",JSONObject.of("kind","agent","executionMode","worker-original")));when(steps.capabilityCalls("run","TOOL","tool")).thenReturn(3L);assertEquals(3,service.agentCalls("run","tool",controlled));verify(steps).capabilityCalls("run","TOOL","tool");assertEquals(0,service.agentCalls("run","tool",JSONObject.of("resourceSnapshots",JSONObject.of("agent",JSONObject.of("kind","agent","executionMode","remote-original")))));}
}
