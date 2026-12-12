package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.*;
import com.ruoyi.common.exception.ServiceException;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class LegacyBotErrorAnalysisControllerTest {
 @Test void usesBoundWorkflowAndKeepsErrorsSeparateFromUserErrors(){var agents=mock(AgentService.class);var errors=mock(WorkflowErrorService.class);when(agents.legacyDetail(7,"3")).thenReturn(JSONObject.of("revision",2,"flowId","fixed-flow"));var request=JSONObject.of("flowId","fixed-flow");when(errors.nodes("3",request)).thenReturn(List.of(JSONObject.of("nodeName","原节点","callNum",2,"errorNum",1)));when(errors.users("3",request)).thenReturn(List.of(JSONObject.of("uid","ruoyi:42","errorCode",23500)));var data=new LegacyBotErrorAnalysisController(agents,errors).read("3",JSONObject.of("botId",7)).data();assertEquals(1,data.getJSONArray("errorList").getJSONObject(0).getIntValue("errorNum"));assertEquals(23500,data.getJSONArray("feedbackList").getJSONObject(0).getIntValue("errorCode"));}
 @Test void cannotReadClientSelectedFlowOrChangedAgentBinding(){var agents=mock(AgentService.class);var errors=mock(WorkflowErrorService.class);var controller=new LegacyBotErrorAnalysisController(agents,errors);assertThrows(ServiceException.class,()->controller.read("3",JSONObject.of("botId",7,"flowId","other")));verifyNoInteractions(agents,errors);when(agents.legacyDetail(7,"3")).thenReturn(JSONObject.of("revision",2,"flowId","one"),JSONObject.of("revision",3,"flowId","two"));assertThrows(ServiceException.class,()->controller.read("3",JSONObject.of("botId",7)));}
}
