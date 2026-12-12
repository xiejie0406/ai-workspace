package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkflowComparisonMigrationTest {
    final WorkflowComparisonMapper mapper=mock(WorkflowComparisonMapper.class);final WorkflowMapper records=mock(WorkflowMapper.class);
    final WorkflowService workflows=mock(WorkflowService.class);final DefaultPersonalSpaceService defaults=mock(DefaultPersonalSpaceService.class);final ResourceAccessService access=mock(ResourceAccessService.class);
    final WorkflowComparisonService service=new WorkflowComparisonService(mapper,records,workflows,defaults,access);
    WorkflowComparisonMigrationTest(){
        when(access.requirePermission(anyString())).thenReturn(7L);var selected=new DefaultPersonalSpaceService.Selection(7,8L,false);
        for(String permission:List.of("paiflow:prompt:edit","paiflow:prompt:query","paiflow:workflow:edit")){when(defaults.select("8",null,permission)).thenReturn(selected);when(defaults.existing(selected,permission)).thenReturn(8L);}
        var workflow=new WorkflowRecord();workflow.setId(12L);workflow.setFlowId("flow-1");workflow.setSpaceId(8L);
        when(workflows.requireFlow(eq("flow-1"),eq(8L),anyString(),eq(3),anyBoolean())).thenReturn(workflow);
        when(mapper.prompt("prompt-1",8)).thenReturn(Map.of("id",15L,"promptKey","prompt-1"));when(mapper.prompt("foreign",8)).thenReturn(null);when(mapper.insert(any())).thenReturn(1);
    }
    @Test void mixedFlowsAndInaccessiblePromptCannotClearPreviousGroups(){
        var second=body();second.put("flowId","foreign");assertThrows(ServiceException.class,()->service.save("8",JSONArray.of(body(),second)));
        var missing=body();missing.put("promptId","foreign");assertThrows(ServiceException.class,()->service.save("8",JSONArray.of(missing)));verify(mapper,never()).clear(anyLong(),anyLong(),anyLong());
    }
    @Test void successfulSaveReplacesOnlyCurrentUsersGroupsAfterValidation(){
        service.save("8",JSONArray.of(body()));verify(mapper).clear(12,7,8);
        @SuppressWarnings("unchecked") org.mockito.ArgumentCaptor<Map<String,Object>> row=org.mockito.ArgumentCaptor.forClass(Map.class);verify(mapper).insert(row.capture());assertEquals(15L,row.getValue().get("promptId"));assertEquals(7L,row.getValue().get("ownerUserId"));assertEquals("{\"prompt\":\"原配置\"}",row.getValue().get("data"));
    }
    @Test void deletedComparisonPreventsNewRunButDoesNotDeleteHistoricalSnapshot(){
        String key="12345678-1234-1234-1234-123456789abc";when(mapper.debugCount(12,7,key)).thenReturn(1L);
        service.remove("8",JSONObject.of("flowId","flow-1","version",key));verify(mapper).retire(12,7,key);verify(mapper,never()).clear(anyLong(),anyLong(),anyLong());
        var fixed=new WorkflowVersionRecord();fixed.setWorkflowId(12L);fixed.setDebugMode("comparison");fixed.setDebugOwnerUserId(7L);fixed.setDebugComparisonId(key);when(records.version(33)).thenReturn(fixed);when(mapper.retired(12,7,key)).thenReturn(1L);
        assertThrows(ServiceException.class,()->service.requireActiveDebug(33));fixed.setDebugMode("ordinary");assertDoesNotThrow(()->service.requireActiveDebug(33));
    }
    static JSONObject body(){return JSONObject.of("flowId","flow-1","promptId","prompt-1","type",1,"data",JSONObject.of("prompt","原配置"));}
}
