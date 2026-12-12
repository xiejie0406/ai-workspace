package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.ApplicationRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ApplicationPublicationProjectionTest {
    @Test void applicationViewReadsActualFixedChannelAndCredentialRecordsInsteadOfHardcodedUnpublished(){
        var mapper=mock(ApplicationMapper.class);var api=mock(ApiKeyMapper.class);var market=mock(CatalogMapper.class);var access=mock(ResourceAccessService.class);
        when(access.requirePermission("paiflow:application:query")).thenReturn(42L);var row=new ApplicationRecord();row.setId("app");row.setSpaceId(3L);row.setOwnerUserId(42L);row.setWorkflowVersionId(8L);row.setRevision(2L);row.setState("READY");when(mapper.find("app")).thenReturn(row);
        var service=new ApplicationService(mapper,mock(AgentMapper.class),mock(WorkflowMapper.class),mock(WorkflowService.class),mock(RunService.class),access,mock(IdentityMappingService.class),mock(DefaultPersonalSpaceService.class));service.usePublicationStores(api,market);
        when(api.publication("app")).thenReturn(Map.of("workflowVersionId",8L,"applicationRevision",2L));when(api.activeCredentials(eq("app"),eq(8L),eq(42L),any())).thenReturn(1L);when(market.countByApplication("app",42)).thenReturn(1L);
        var view=service.detail("app");assertEquals("active",view.getString("publicationStatus"));assertEquals("configured",view.getString("credentialStatus"));assertTrue(view.getJSONArray("publishChannels").contains("API"));assertTrue(view.getJSONArray("publishChannels").contains("MARKET"));assertNull(view.get("appKey"));assertNull(view.get("appSecret"));
        when(api.publication("app")).thenReturn(Map.of("workflowVersionId",9L,"applicationRevision",3L));when(market.countByApplication("app",42)).thenReturn(0L);assertEquals("unpublished",service.detail("app").getString("publicationStatus"));
    }
}
