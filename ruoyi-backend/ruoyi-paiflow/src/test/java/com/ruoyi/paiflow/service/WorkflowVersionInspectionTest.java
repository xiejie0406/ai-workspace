package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowScopeFacade;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class WorkflowVersionInspectionTest {
 final WorkflowService workflows=mock(WorkflowService.class);final WorkflowMapper mapper=mock(WorkflowMapper.class);final WorkflowPublicationMapper published=mock(WorkflowPublicationMapper.class);final AgentService agents=mock(AgentService.class);final LegacyWorkflowScopeFacade legacy=mock(LegacyWorkflowScopeFacade.class);final PublicationManagementService management=mock(PublicationManagementService.class);final ResourceAccessService access=mock(ResourceAccessService.class);
 final WorkflowVersionInspectionService service=new WorkflowVersionInspectionService(workflows,mapper,published,agents,legacy,management,access);
 JSONObject version(){return JSONObject.of("id",8L,"workflowId",4L,"spaceId",3L,"sysData","{\"nodes\":[]}");}
 void setup(){var flow=new WorkflowRecord();flow.setId(4L);flow.setSpaceId(3L);flow.setFlowId("owned-flow");when(mapper.findByFlowId("owned-flow")).thenReturn(flow);when(workflows.require(4,3L,"paiflow:workflow:query",3,false)).thenReturn(flow);var fixed=new WorkflowVersionRecord();fixed.setId(8L);when(mapper.versionByName(4,"v1")).thenReturn(fixed);when(workflows.versionDetail(8)).thenReturn(version());when(agents.detail(2,null)).thenReturn(JSONObject.of("workflowId",4L,"spaceId",3L));}
 @Test void systemDataUsesBoundAgentFixedVersionNotMutableDraft(){setup();assertEquals(version().get("sysData"),service.systemData(JSONObject.of("botId",2,"name","v1"),"3").get("sysData"));verify(agents).legacyDetail(2,"3");assertEquals(409,assertThrows(ServiceException.class,()->service.systemData(JSONObject.of("botId",2,"name","v1","flowId","foreign"),"3")).getCode());verify(mapper,never()).latestVersion(anyLong());}
 @Test void originalHaveFlagTracksAbsenceOfActualSuccess(){setup();when(published.published(4,3)).thenReturn(List.of());var request=JSONObject.of("flowId","owned-flow","name","v1");assertEquals(true,service.hasSystemData(request,"3").get("haveSysData"));when(published.published(4,3)).thenReturn(List.of(Map.of("versionId",8L,"publishChannel",3)));assertEquals(false,service.hasSystemData(request,"3").get("haveSysData"));verify(legacy,times(2)).detail(4,"3",null);}
 @Test void clientSuccessCannotCreateChannelFact(){when(workflows.versionDetail(8)).thenReturn(version());when(published.published(4,3)).thenReturn(List.of());assertEquals(409,assertThrows(ServiceException.class,()->service.reconcile(JSONObject.of("id",8,"publishResult","Success"),"3")).getCode());when(published.published(4,3)).thenReturn(List.of(Map.of("versionId",8L,"publishChannel",3)));assertEquals("Success",service.reconcile(JSONObject.of("id",8,"publishChannel",3,"publishResult","Success"),"3").get("publishResult"));assertEquals(409,assertThrows(ServiceException.class,()->service.reconcile(JSONObject.of("id",8,"publishChannel",1,"publishResult","Success"),"3")).getCode());verify(access,times(3)).requireSpace(3,"paiflow:publication:query",3,false);}
}
