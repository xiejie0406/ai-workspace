package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PublicationReadinessQueryTest {
    PublicationManagementService service;ApplicationMapper apps;PublicationPreparationMapper preparations;PublicationReadinessService readiness;ResourceAccessService access;ApplicationRecord app;PublicationPreparationRecord prepared;
    @BeforeEach void setup(){
        var agents=mock(AgentService.class);var workflows=mock(WorkflowService.class);apps=mock(ApplicationMapper.class);preparations=mock(PublicationPreparationMapper.class);readiness=mock(PublicationReadinessService.class);access=mock(ResourceAccessService.class);
        when(workflows.detail(9,null)).thenReturn(JSONObject.of("spaceId",3L));when(agents.bindingView(9)).thenReturn(JSONObject.of("botId",7L));when(agents.detail(7,null)).thenReturn(JSONObject.of("botId",7L,"workflowId",9L,"spaceId",3L));when(access.requirePermission(anyString())).thenReturn(42L);
        service=new PublicationManagementService(agents,mock(ApplicationService.class),mock(ApiKeyService.class),mock(CatalogService.class),mock(AgentTemplateCatalog.class),mock(ApiKeyMapper.class),mock(PublicationPreparationService.class),preparations,mock(WorkflowMapper.class),workflows,access);service.useReadiness(apps,readiness);
        app=new ApplicationRecord();app.setId("app");app.setOwnerUserId(42L);app.setSpaceId(3L);app.setRevision(2L);app.setWorkflowVersionId(5L);app.setDeleted(0);app.setState("READY");
        prepared=new PublicationPreparationRecord();prepared.setId("p");prepared.setAgentId(7L);prepared.setWorkflowId(9L);prepared.setApplicationId("app");prepared.setApplicationRevision(2L);prepared.setWorkflowVersionId(5L);prepared.setState("PENDING");prepared.setChannel("API");when(apps.find("app")).thenReturn(app);when(preparations.list(3,42,0,1000)).thenReturn(List.of(prepared));
    }
    @Test void onlyCurrentUniquePreparedVersionWithReadinessCanPublish(){assertTrue(service.canPublishWorkflow(9,"3"));verify(readiness).verify(prepared,app);}
    @Test void readyAppAloneOrAmbiguousPreparationsDoNotAuthorizePublish(){when(preparations.list(3,42,0,1000)).thenReturn(List.of());assertFalse(service.canPublishWorkflow(9,"3"));when(preparations.list(3,42,0,1000)).thenReturn(List.of(prepared,prepared));assertFalse(service.canPublishWorkflow(9,"3"));verifyNoInteractions(readiness);}
    @Test void revokedResourceOrAppChangingAfterPreflightIsNotReady(){doThrow(new ServiceException("资源已撤销",409)).when(readiness).verify(prepared,app);assertFalse(service.canPublishWorkflow(9,"3"));reset(readiness);doAnswer(call->{app.setRevision(3L);return null;}).when(readiness).verify(prepared,app);assertFalse(service.canPublishWorkflow(9,"3"));}
    @Test void missingCurrentCreatePermissionIsFalseWithoutResourcePreflight(){when(access.requirePermission("paiflow:publication:create")).thenThrow(new ServiceException("无权限",403));assertFalse(service.canPublishWorkflow(9,"3"));verifyNoInteractions(readiness);}
}
