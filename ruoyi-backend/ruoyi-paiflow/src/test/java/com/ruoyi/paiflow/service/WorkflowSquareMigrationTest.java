package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class WorkflowSquareMigrationTest {
 final CatalogMapper mapper=mock(CatalogMapper.class);final CatalogService catalog=mock(CatalogService.class);final WorkflowMapper versions=mock(WorkflowMapper.class);final WorkflowService workflows=mock(WorkflowService.class);final ConfigInfoService config=mock(ConfigInfoService.class);final ResourceAccessService access=mock(ResourceAccessService.class);
 final WorkflowSquareService service=new WorkflowSquareService(mapper,catalog,versions,workflows,config,access);
 WorkflowSquareMigrationTest(){when(access.requirePermission(anyString())).thenReturn(7L);when(mapper.list(eq(7L),anyList(),any(),eq(false),eq(0L),eq(1001))).thenReturn(List.of(row(1,7,"PUBLIC"),row(2,9,"PUBLIC"),row(3,7,"PRIVATE")));for(long i=1;i<=3;i++){var fixed=new WorkflowVersionRecord();fixed.setId(i+10);fixed.setWorkflowId(i+20);fixed.setSpaceId(8L);fixed.setOwnerUserId(i==2?9L:7L);fixed.setFlowId("flow-"+i);fixed.setVersionNum("fixed-"+i);when(versions.version(i+10)).thenReturn(fixed);}}
 @Test void originalOwnPublicFilterDoesNotExposePrivateMetadataAndPaginationIsAfterFiltering(){assertEquals(2,service.page(1,20,null,null,null).getIntValue("totalCount"));var own=service.page(1,1,null,2,null);assertEquals(1,own.getIntValue("totalCount"));assertEquals(1,own.getJSONArray("pageData").getJSONObject(0).getLongValue("id"));assertTrue(service.page(2,1,null,2,null).getJSONArray("pageData").isEmpty());}
 @Test void publicCopyUsesExistingExplicitCopyGrantAndReturnsNewWorkflowIdentity(){when(catalog.copy(1,"8","新流程")).thenReturn(JSONObject.of("workflowId",40,"botId",50));when(workflows.detail(40,null)).thenReturn(JSONObject.of("id",40));var copied=service.copy("8",JSONObject.of("id",1,"name","新流程"));assertEquals(40,copied.getIntValue("id"));assertEquals(50,copied.getIntValue("agentId"));assertEquals(1,copied.getIntValue("sourceCatalogId"));}
 @Test void conflictingTargetSpaceCannotReachCopy(){assertThrows(ServiceException.class,()->service.copy("8",JSONObject.of("id",1,"spaceId",9)));verifyNoInteractions(catalog);}
 static CatalogRecord row(long id,long owner,String visibility){var row=new CatalogRecord();row.setId(id);row.setOwnerUserId(owner);row.setSpaceId(8L);row.setVersion(3);row.setVisibility(visibility);row.setWorkflowVersionId(id+10);row.setTagsJson("[]");row.setName("公开流程"+id);row.setAllowCopy(false);return row;}
}
