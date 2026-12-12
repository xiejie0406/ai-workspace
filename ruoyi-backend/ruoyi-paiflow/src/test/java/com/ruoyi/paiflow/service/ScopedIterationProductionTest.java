package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 当前中心版本/准入/租约/持久事件与原Python迭代Factory的同次隔离运行。 */
class ScopedIterationProductionTest extends StaticQuestionAnswerTestFixture {
 CompletedOutputSources completed;
 @BeforeEach void scopedSetup()throws Exception {
  try(var sql=schema.createStatement()){String ddl=Files.readString(Path.of("sql","027-paiflow-dynamic-model-codec.sql")).replaceAll("(?m)^--.*$","").replace("DROP CHECK ","DROP CONSTRAINT ");for(String statement:ddl.split(";"))if(!statement.isBlank())sql.execute(statement);}
  completed=new CompletedOutputSources(mock(ToolMapper.class),mock(ModelOperationMapper.class),checkpointMapper);
  leases.useCompletedSources(KnowledgeProProductionTest.provider(completed));
 }
 JSONObject nestedGraph(){var graph=new ScopedCompletedSourcesTest.Fixture().graph;for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;var data=node.getJSONObject("data");String type=ModelNodeSemantics.type(node);data.put("nodeMeta",JSONObject.of("nodeType",type,"aliasName",node.get("id")));data.getJSONObject("nodeParam").putIfAbsent("outputMode",0);}return graph;}
 JSONObject claimNested(){var version=version(nestedGraph());var view=runs.create(version,"python",new JSONObject(),"nested_"+UUID.randomUUID(),300);var task=leases.claim(worker);assertEquals(view.runId(),task.get("runId"));assertEquals(DslCodec.V4,task.get("executionCodec"));return task;}
 @Test void originalNestedPureFactoryRunsEachBatchAndCentreRebuildsFinalAggregate()throws Exception {
  var task=claimNested();var result=execute(task);assertEquals("COMPLETED",result.get("state"));var run=runMapper.find(task.getString("runId"));assertEquals("COMPLETED",run.getState());
  var events=new JSONArray();for(var row:runMapper.eventsThrough(run.getId(),0,run.getLastEventSeq(),1000))events.add(JSON.parseObject(row.eventJson()));
  var inputs=completed.values(run,task.getJSONObject("dsl"),DataWorkerOperationService.find(task.getJSONObject("dsl"),"node-end::root"),events);
  assertEquals(JSONArray.of(JSONArray.of("a","b"),JSONArray.of("c")),inputs.get("answer"));
  assertEquals(3,events.stream().map(value->(JSONObject)value).filter(event->"text-joiner::inside".equals(event.get("nodeId"))&&"node.completed".equals(event.get("eventType"))).count());
  for(Object raw:events)com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowStreamCodec.project(run,(JSONObject)raw,null);
 }
 @Test void nextInnerStartCannotClaimArrayIndexOutsideActualContainer()throws Exception {
  var task=claimNested();leases.beginExecution(task.getString("runId"),worker,task.getString("leaseId"),task.getIntValue("attempt"));
  append(task,"node-start::root",null,"node.started");append(task,"node-start::root",null,"node.completed");append(task,"iteration::outer",null,"node.started");
  var before=runMapper.find(task.getString("runId"));var event=packet(task,"iteration-node-start::outer","iteration::outer:2","node.started",before.getLastEventSeq()+1);
  assertEquals(403,assertThrows(ServiceException.class,()->leases.append(before.getId(),worker,event)).getCode());assertEquals(before.getLastEventSeq(),runMapper.find(before.getId()).getLastEventSeq());
 }
 void append(JSONObject task,String node,String scope,String kind){var row=runMapper.find(task.getString("runId"));leases.append(row.getId(),worker,packet(task,node,scope,kind,row.getLastEventSeq()+1));}
 JSONObject packet(JSONObject task,String node,String scope,String kind,long seq){var event=JSONObject.of("schemaVersion","paiflow.events.v1","runId",task.get("runId"),"leaseId",task.get("leaseId"),"attempt",task.get("attempt"),"seq",seq,"eventType",kind,"timestamp",clock.instant().toString(),"nodeId",node,"payload",JSONObject.of("legacyFrame",JSONObject.of("id",task.get("runId"),"code",0,"workflow_step",JSONObject.of("node",JSONObject.of("id",node,"outputs",new JSONObject())))));if(scope!=null)event.put("iterationId",scope);return event;}
 JSONObject execute(JSONObject task)throws Exception {return ProductionStdioRun.execute(this,task,(path,body)->{throw new AssertionError(path);});}

}
