package com.ruoyi.paiflow.service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.CatalogRecord;
import com.ruoyi.paiflow.domain.WorkflowVersionRecord;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.mapper.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CatalogServiceTest {
    private final CatalogMapper mapper=mock(CatalogMapper.class);
    private final ResourceAccessService access=mock(ResourceAccessService.class);
    private CatalogService service(){when(access.requirePermission("paiflow:agent:query")).thenReturn(42L);return new CatalogService(mapper,access,mock(IdentityMappingService.class),mock(AgentTemplateCatalog.class),mock(PublicationPreparationService.class),mock(PublicationPreparationMapper.class),mock(ApplicationMapper.class),mock(AgentMapper.class));}
    @Test void preservesOriginalCategoryExpansion(){assertEquals(List.of(10,11,37,16,18),CatalogService.categories(10));assertEquals(List.of(13,12,23,21),CatalogService.categories(13));assertEquals(List.of(15,19,22,20,39),CatalogService.categories(15));assertEquals(List.of(5),CatalogService.categories(5));assertThrows(ServiceException.class,()->CatalogService.categories(-1));}
    @Test void paginationIsBoundedBeforeMapperAccess(){var service=service();assertThrows(ServiceException.class,()->service.page(null,null,0,20,false));assertThrows(ServiceException.class,()->service.page(null,null,1,51,false));verifyNoInteractions(mapper);}
    @Test void cannotFavoritePrivateOrWithdrawnListing(){var service=service();when(mapper.find(9,42)).thenReturn(null);assertThrows(ServiceException.class,()->service.favorite(9,true));verify(mapper,never()).favorite(anyLong(),anyLong());}
    @Test void unfavoriteRemainsPossibleAfterListingWasRemoved(){service().favorite(9,false);verify(mapper).unfavorite(9,42);verify(mapper,never()).find(anyLong(),anyLong());}
    @Test void projectionDoesNotGrantSourceSpaceOrRunPermission(){var row=new CatalogRecord();row.setId(9L);row.setAgentId(20L);row.setSpaceId(30L);row.setOwnerUserId(42L);row.setName("public title");row.setFavorite(true);
        var value=CatalogService.view(row);assertEquals(9L,value.getLongValue("botId"));assertTrue(value.getBooleanValue("isFavorite"));assertFalse(value.containsKey("spaceId"));assertFalse(value.containsKey("ownerUserId"));assertFalse(value.containsKey("agentId"));assertEquals("requires_channel_publication",value.getString("invocationStatus"));}
    @Test void publicDisplayAloneDoesNotPermitCopy(){var service=service();var row=new CatalogRecord();row.setAllowCopy(false);when(mapper.find(9,42)).thenReturn(row);assertThrows(ServiceException.class,()->service.copy(9,"3",null));}
    @Test void copyUsesFixedVersionAndTargetCreationWithoutGivingSourceResourcePermissions(){
        var service=service();var versions=mock(WorkflowMapper.class);var agents=mock(AgentService.class);service.useCopyServices(versions,agents);
        var row=new CatalogRecord();row.setId(9L);row.setSpaceId(3L);row.setWorkflowVersionId(7L);row.setName("public");row.setDescription("description");row.setBotType(10);row.setRevision(0L);row.setAllowCopy(true);when(mapper.find(9,42)).thenReturn(row);
        var fixed=new WorkflowVersionRecord();fixed.setId(7L);fixed.setSpaceId(3L);fixed.setEngineProfile("python");fixed.setCanvasJson("{\"nodes\":[{\"data\":{\"nodeParam\":{\"uid\":\"original-owner\",\"modelId\":17}}}],\"edges\":[]}");fixed.setAdvancedConfigJson("{\"prologue\":{\"prologueText\":\"hello\",\"inputExample\":[]}}");fixed.setFlowConfigJson("{\"timeout\":30}");when(versions.version(7)).thenReturn(fixed);
        when(agents.publicCopy(eq("8"),any())).thenReturn(JSONObject.of("id",55));var result=service.copy(9,"8","copy");
        var capture=org.mockito.ArgumentCaptor.forClass(JSONObject.class);verify(agents).publicCopy(eq("8"),capture.capture());var request=capture.getValue();assertEquals("",request.getJSONObject("data").getJSONArray("nodes").getJSONObject(0).getJSONObject("data").getJSONObject("nodeParam").getString("uid"));assertEquals(17,request.getJSONObject("data").getJSONArray("nodes").getJSONObject(0).getJSONObject("data").getJSONObject("nodeParam").getIntValue("modelId"));
        assertEquals(30,request.getJSONObject("flowConfig").getIntValue("timeout"));assertEquals("requires_target_resource_binding",result.getString("resourceAuthorizationStatus"));verify(access,never()).requireSpace(eq(3L),anyString(),anyInt(),anyBoolean());
    }
    @Test void initiatorCleanupDoesNotDeleteBusinessUidFields(){
        var canvas=JSON.parseObject("{\"uid\":\"business-root\",\"nodes\":[{\"data\":{\"nodeParam\":{\"uid\":\"source\",\"payload\":{\"uid\":\"business\"}}}}]}");CatalogService.clearInitiator(canvas);
        assertEquals("business-root",canvas.getString("uid"));assertEquals("business",canvas.getJSONArray("nodes").getJSONObject(0).getJSONObject("data").getJSONObject("nodeParam").getJSONObject("payload").getString("uid"));
    }
}
