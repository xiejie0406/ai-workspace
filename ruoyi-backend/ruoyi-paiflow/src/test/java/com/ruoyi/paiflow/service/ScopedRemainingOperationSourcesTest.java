package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import java.util.function.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 完成来源层：同画布节点两轮原帧必须各取自己的唯一操作，不以Worker输出代替回执。 */
class ScopedRemainingOperationSourcesTest {
    static final String A="iteration::outer:0/iteration::inner:0",B="iteration::outer:0/iteration::inner:1";
    record Fixture(RunRecord run,JSONObject node,Map<String,Object> first,Map<String,Object> second){}
    Fixture fixture(String type,JSONArray outputs){
        var node=JSONObject.of("id",type+"::source","data",JSONObject.of("outputs",outputs));var run=new RunRecord();run.setId("run");run.setLeaseId("lease");run.setAttempt(1);run.setSpaceId(8L);run.setOwnerUserId(7L);run.setWorkflowVersionId(9L);run.setAssignmentJson(JSONObject.of("dslHash","fixed-hash","dsl",JSONObject.of("nodes",JSONArray.of(node)),"resourceSnapshots",new JSONObject()).toJSONString());
        return new Fixture(run,node,row(run,node,"op-a",A),row(run,node,"op-b",B));
    }
    Map<String,Object> row(RunRecord run,JSONObject node,String id,String scope){
        var binding=JSONObject.of("workflowVersionId","9","dslHash","fixed-hash","nodeId",node.get("id"),"iterationId",scope,"resourceId","resource","descriptor",new JSONObject());var row=new LinkedHashMap<String,Object>();row.put("id",id);row.put("runId",run.getId());row.put("leaseId",run.getLeaseId());row.put("attempt",1);row.put("spaceId",8L);row.put("ownerUserId",7L);row.put("nodeId",IterationOperationScope.ledgerNodeId(node.getString("id"),scope));row.put("bindingJson",binding.toJSONString());row.put("state","COMPLETED");row.put("stopConfirmed",1);row.put("stopProofId","finish:"+"a".repeat(64));row.put("lastSeq",1L);return row;
    }
    static JSONArray outputs(String name){return JSONArray.of(JSONObject.of("name",name,"schema",JSONObject.of("type","string")));}
    void check(Fixture f,BiFunction<JSONObject,String,JSONObject> completed,String field){
        assertEquals("first",completed.apply(f.node,A).get(field));assertEquals("second",completed.apply(f.node,B).get(field));
        assertEquals(403,assertThrows(ServiceException.class,()->completed.apply(f.node,null)).getCode());
        assertEquals(403,assertThrows(ServiceException.class,()->completed.apply(f.node,"iteration::outer:0/iteration::inner:2")).getCode());
        f.second.put("bindingJson",f.first.get("bindingJson"));assertEquals(403,assertThrows(ServiceException.class,()->completed.apply(f.node,B)).getCode());
    }
    List<Map<String,Object>> frame(String id,long after,Function<String,JSONObject> make){return after==0?List.of(Map.of("seq",1L,"frameJson",make.apply(id).toJSONString())):List.of();}
    @Test void rpaFinalFrameStaysInExactIteration(){
        var f=fixture("rpa",outputs("value"));var mapper=mock(RpaExecutionMapper.class);when(mapper.forRun("run")).thenReturn(List.of(f.first,f.second));when(mapper.lockOperation(anyString())).thenAnswer(call->"op-a".equals(call.getArgument(0))?f.first:f.second);when(mapper.frames(anyString(),anyLong(),anyInt())).thenAnswer(call->frame(call.getArgument(0),call.getArgument(1),id->JSONObject.of("code",0,"message","ok","sid",id,"data",JSONObject.of("value",id.equals("op-a")?"first":"second"))));
        var service=new RpaWorkerOperationService(mapper,null,null,null,mock(RpaRuntimeCatalog.class),null,null,null,mock(PlatformTransactionManager.class),null);
        try{check(f,(node,scope)->service.completed(f.run,node,scope),"value");}finally{service.close();}
    }
    @Test void professionalOriginalAnswerStaysInExactIteration(){
        var fields=outputs("output");fields.add(JSONObject.of("name","result","schema",JSONObject.of("type","array","items",JSONObject.of("type","object"))));var f=fixture("knowledge-pro-base",fields);var mapper=mock(KnowledgeProExecutionMapper.class);when(mapper.forRun("run")).thenReturn(List.of(f.first,f.second));when(mapper.lockOperation(anyString())).thenAnswer(call->"op-a".equals(call.getArgument(0))?f.first:f.second);when(mapper.frames(anyString(),anyLong(),anyInt())).thenAnswer(call->frame(call.getArgument(0),call.getArgument(1),id->JSONObject.of("code",0,"data",JSONObject.of("content_type","answer","content",id.equals("op-a")?"first":"second"))));
        var service=new KnowledgeProWorkerOperationService(mapper,null,null,null,mock(KnowledgeProRuntimeCatalog.class),null,null,null,mock(PlatformTransactionManager.class));
        try{check(f,(node,scope)->service.completed(f.run,node,scope),"output");}finally{service.close();}
    }
    @Test void agentOriginalFramesStayInExactIteration(){
        var f=fixture("agent",outputs("output"));var mapper=mock(AgentExecutionMapper.class);when(mapper.forRun("run")).thenReturn(List.of(f.first,f.second));when(mapper.lockOperation(anyString())).thenAnswer(call->"op-a".equals(call.getArgument(0))?f.first:f.second);when(mapper.frames(anyString(),anyLong(),anyInt())).thenAnswer(call->frame(call.getArgument(0),call.getArgument(1),id->JSONObject.of("code",0,"choices",JSONArray.of(JSONObject.of("finish_reason","stop","delta",JSONObject.of("content",id.equals("op-a")?"first":"second"))))));
        var service=new AgentWorkerOperationService(mapper,null,null,null,mock(AgentRuntimeCatalog.class),null,null,null,mock(PlatformTransactionManager.class));
        try{check(f,(node,scope)->service.completed(f.run,node,scope),"output");}finally{service.close();}
    }
}
