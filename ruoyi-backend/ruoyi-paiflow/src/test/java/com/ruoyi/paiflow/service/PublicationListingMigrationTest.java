package com.ruoyi.paiflow.service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PublicationListingMigrationTest {
    @Test void onlinePaginationFiltersActualApiOrMarketIdsBeforeSelectingPage() {
        var agents=mock(AgentMapper.class);var facts=mock(AgentPublicationMapper.class);var personal=mock(DefaultPersonalSpaceService.class);var access=mock(ResourceAccessService.class);var selected=mock(DefaultPersonalSpaceService.Selection.class);when(personal.select("3",null,"paiflow:agent:query")).thenReturn(selected);when(personal.existing(selected,"paiflow:agent:query")).thenReturn(3L);var space=new SpaceRecord();space.setId(3L);space.setKind("team");when(access.requireSpace(3,"paiflow:publication:query",3,false)).thenReturn(space);
        when(facts.states(3,null)).thenReturn(List.of(Map.of("agentId",1L,"apiActive",true),Map.of("agentId",2L,"marketActive",false)));var row=new AgentRecord();row.setId(1L);row.setOwnerUserId(42L);row.setName("API agent");row.setRevision(4L);when(agents.countWithIds(3,null,null,List.of(1L),false)).thenReturn(3L);when(agents.publicationList(3,null,null,"createTime","ASC",0,1,List.of(1L),false)).thenReturn(List.of(row));
        var service=new PublicationListingService(agents,facts,personal,access,mock(AgentService.class));var result=service.list("3",1,1,null,"1",null,"createTime","ASC");assertEquals(3,result.getIntValue("total"));assertTrue(result.getBooleanValue("hasNext"));assertFalse(result.getBooleanValue("hasPrevious"));assertEquals(List.of("API"),result.getJSONArray("records").getJSONObject(0).getJSONArray("publishChannels"));verify(agents).publicationList(3,null,null,"createTime","ASC",0,1,List.of(1L),false);
        service.list("3",1,10,null,"0",null,"createTime","DESC");verify(agents).countWithIds(3,null,null,List.of(1L),true);
    }
    @Test void invalidSortIsRejectedBeforeAnyDirectoryAccessAndTraceDoesNotReturnFakeEmptySuccess(){var agents=mock(AgentMapper.class);var views=mock(AgentService.class);var service=new PublicationListingService(agents,mock(AgentPublicationMapper.class),mock(DefaultPersonalSpaceService.class),mock(ResourceAccessService.class),views);assertThrows(ServiceException.class,()->service.list("3",1,10,null,null,null,"createTime;DROP","DESC"));verifyNoInteractions(agents);when(views.detail(7,null)).thenReturn(com.alibaba.fastjson2.JSONObject.of("spaceId",3L));assertEquals(503,assertThrows(ServiceException.class,()->service.requireTrace(7,"3")).getCode());verify(views).legacyDetail(7,"3");}
}
