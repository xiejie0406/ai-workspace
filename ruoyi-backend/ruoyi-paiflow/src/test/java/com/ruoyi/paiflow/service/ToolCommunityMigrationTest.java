package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ToolCommunityMigrationTest {
    final ToolCommunityMapper mapper=mock(ToolCommunityMapper.class);
    final ToolMapper tools=mock(ToolMapper.class);
    final ToolService toolService=mock(ToolService.class);
    final ResourceAccessService access=mock(ResourceAccessService.class);
    final ConfigInfoService config=mock(ConfigInfoService.class);
    final McpResourceService mcp=mock(McpResourceService.class);
    final PermissionService permissions=mock(PermissionService.class);
    final ToolCommunityService service=new ToolCommunityService(mapper,tools,toolService,access,config,mcp,permissions);
    ToolCommunityMigrationTest(){when(access.requirePermission(anyString())).thenReturn(7L);when(mapper.published()).thenReturn(List.of(published()));}
    @Test void originalFavoriteFlagWritesCurrentUserAndSeparatesNamespaces(){
        service.favorite("8","plugin-1",0,false);service.favorite("8","server-1",1,true);
        verify(mapper).favorite(7L,"HTTP","plugin-1");verify(mapper).unfavorite(7L,"MCP","server-1");verify(mcp).detail("8","server-1");
        assertThrows(ServiceException.class,()->service.favorite("8","plugin-1",2,false));
    }
    @Test void publicFixedVersionNeverExposesManagedCredential(){
        var detail=service.publicDetail(12);assertEquals("",detail.getString("authInfo"));assertFalse(detail.toJSONString().contains("secret-ref"));assertEquals(13L,detail.getLongValue("versionId"));
        assertThrows(ServiceException.class,()->service.publicDetail(99));
    }
    @Test void favoritesAndSearchAreAppliedBeforePaginationForCurrentUser(){
        when(mapper.favorites(7)).thenReturn(List.of(Map.of("kind","HTTP","resource","plugin-1")));
        var result=service.page("8",JSONObject.of("favoriteFlag",1,"content","Alpha","pageSize",1));
        assertEquals(1,result.getIntValue("total"));assertTrue(result.getJSONArray("records").getJSONObject(0).getBooleanValue("isFavorite"));
        assertEquals(0,service.page("8",JSONObject.of("content","Missing")).getIntValue("total"));
        verify(mapper,atLeastOnce()).favorites(7);verifyNoInteractions(mcp);
    }
    @Test void revokedPermissionCannotWriteFavorite(){
        when(access.requirePermission("paiflow:tool:favorite")).thenReturn(7L).thenThrow(new ServiceException("revoked",403));
        assertThrows(ServiceException.class,()->service.favorite("8","plugin-1",0,false));verify(mapper,never()).favorite(anyLong(),anyString(),anyString());
    }
    @Test void staleDraftCannotBecomePublic(){
        when(toolService.scope("8",null,"paiflow:tool:publish",false)).thenReturn(8L);
        when(tools.lock(12)).thenReturn(Map.of("spaceId",8L,"ownerUserId",7L,"revision",4L,"enabled",1,"temporary",0));
        assertThrows(ServiceException.class,()->service.publish("8",12,3));verify(mapper,never()).publish(anyLong(),anyLong(),anyLong(),anyLong(),anyString());
    }
    static Map<String,Object> published(){
        var configuration=JSONObject.of("description","public description","credentialRef","secret-ref","openApiSchema",JSONObject.of("openapi","3.0.3","info",JSONObject.of("title","Alpha","version","1"),"paths",new JSONObject()));
        return Map.of("id",12L,"pluginId","plugin-1","name","Alpha","versionId",13L,"version",1,"configurationJson",configuration.toJSONString());
    }
}
