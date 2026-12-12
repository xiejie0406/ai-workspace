package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkflowFeedbackMigrationTest {
    final WorkflowFeedbackMapper mapper=mock(WorkflowFeedbackMapper.class);
    final RunMapper runs=mock(RunMapper.class);final WorkflowMapper workflows=mock(WorkflowMapper.class);final AgentMapper agents=mock(AgentMapper.class);
    final WorkflowService workflowService=mock(WorkflowService.class);final DefaultPersonalSpaceService defaults=mock(DefaultPersonalSpaceService.class);
    final ResourceAccessService access=mock(ResourceAccessService.class);final IdentityMappingService identities=mock(IdentityMappingService.class);
    final WorkflowFeedbackService service=new WorkflowFeedbackService(mapper,runs,workflows,agents,workflowService,defaults,access,identities,"images.example.com");
    final RunRecord run=new RunRecord();
    WorkflowFeedbackMigrationTest(){
        when(access.requirePermission(anyString())).thenReturn(7L);var selection=new DefaultPersonalSpaceService.Selection(7,8L,false);
        when(defaults.select("8",null,"paiflow:run:feedback")).thenReturn(selection);when(defaults.existing(selection,"paiflow:run:feedback")).thenReturn(8L);
        run.setId("run-1");run.setOwnerUserId(7L);run.setSpaceId(8L);run.setWorkflowId(12L);run.setState("FAILED");run.setExecutionStartedAt(LocalDateTime.of(2026,12,6,1,0));run.setUpdateTime(run.getExecutionStartedAt().plusSeconds(2));run.setResultJson("{\"error\":{\"code\":\"provider-1003\"}}");when(runs.find("run-1")).thenReturn(run);
        var workflow=new WorkflowRecord();workflow.setId(12L);workflow.setSpaceId(8L);workflow.setFlowId("flow-1");when(workflowService.require(12L,8L,"paiflow:workflow:query",3,false)).thenReturn(workflow);
        var agent=new AgentRecord();agent.setId(13L);agent.setSpaceId(8L);agent.setDeleted(0);when(agents.byWorkflow(12)).thenReturn(agent);
        var user=new SysUser();user.setNickName("当前用户");var login=new LoginUser();login.setUser(user);when(identities.current()).thenReturn(login);when(mapper.insert(any())).thenReturn(1);
    }
    @Test void feedbackUsesActualRunIdentityErrorAndTimingInsteadOfBrowserClaims(){
        service.create("8",JSONObject.of("sid","run-1","flowId","flow-1","botId",13,"description","错误报告","status","COMPLETED","errorCode","fake"));
        @SuppressWarnings("unchecked") ArgumentCaptor<Map<String,Object>> saved=ArgumentCaptor.forClass(Map.class);verify(mapper).insert(saved.capture());
        assertEquals("FAILED",saved.getValue().get("status"));assertEquals("provider-1003",saved.getValue().get("errorCode"));assertEquals(2000L,saved.getValue().get("costTime"));assertEquals("当前用户",saved.getValue().get("userName"));assertFalse(saved.getValue().containsKey("token"));
    }
    @Test void foreignRunOrWrongAgentNeverWritesFeedback(){
        run.setOwnerUserId(99L);assertThrows(ServiceException.class,()->service.create("8",body()));run.setOwnerUserId(7L);
        var wrong=body();wrong.put("botId",99);assertThrows(ServiceException.class,()->service.create("8",wrong));verify(mapper,never()).insert(any());
    }
    @Test void credentialFieldsAreRejectedBeforeFeedbackIsPersisted(){var body=body();body.put("token","browser-credential");assertThrows(ServiceException.class,()->service.create("8",body));verify(mapper,never()).insert(any());}
    @Test void imagesRequireApprovedStorageAndCannotEscapeLocalProfile(){
        assertEquals("/profile/a.png",service.image("/profile/a.png"));assertEquals("https://images.example.com/a.png",service.image("https://images.example.com/a.png"));
        for(String url:List.of("/profile/../private.png","/profile/%2e%2e/private.png","https://images.example.com@evil.example/a.png","https://evil.example/a.png","http://images.example.com/a.png"))assertThrows(ServiceException.class,()->service.image(url),url);
    }
    static JSONObject body(){return JSONObject.of("sid","run-1","flowId","flow-1","botId",13,"description","报告");}
}
