package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.junit.jupiter.api.*;
import okhttp3.mockwebserver.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 同一个真实模型节点在两层三次batch内具有独立中心调用，原算法与实际私有HTTP出口均执行。 */
class ScopedModelProductionTest extends AgentProductionTestFixture {
 ModelOperationMapper ordinaryMapper;ModelOperationService ordinaryCalls;
 final List<String> requested=new java.util.concurrent.CopyOnWriteArrayList<>();
 @BeforeEach void modelSetup()throws Exception {
  var config=sessions.getConfiguration();try(var xml=getClass().getResourceAsStream("/mapper/paiflow/ModelOperationMapper.xml")){new XMLMapperBuilder(xml,config,"ModelOperationMapper",config.getSqlFragments()).parse();}ordinaryMapper=sessions.getMapper(ModelOperationMapper.class);
  completed=new CompletedOutputSources(mock(ToolMapper.class),ordinaryMapper,checkpointMapper);leases.useCompletedSources(provider(completed));
  var target=new ModelOperationService(ordinaryMapper,runMapper,spaces,leases,installed.catalog());target.useCurrentSession(sessions);target.useCompletedSources(completed);ordinaryCalls=proxy(target);
  target.usePorts(provider(new ManagedModelInvocationPolicy(runtime,installed.catalog(),ordinaryMapper)),provider(runtime),provider(modelProducer),provider(ordinaryCalls));runs.useModelOperations(provider(ordinaryCalls));
  upstream.setDispatcher(new Dispatcher(){@Override public MockResponse dispatch(RecordedRequest request){var body=JSON.parseObject(request.getBody().readUtf8());String current=body.getJSONArray("messages").getJSONObject(body.getJSONArray("messages").size()-1).getString("content");requested.add(current);String packet=JSONObject.of("id","scoped-model","object","chat.completion.chunk","created",1700000000,"model","fixed-model","choices",JSONArray.of(JSONObject.of("index",0,"delta",JSONObject.of("content","echo="+current),"finish_reason","stop")),"usage",JSONObject.of("prompt_tokens",2,"completion_tokens",3,"total_tokens",5)).toJSONString();return new MockResponse().setHeader("Content-Type","text/event-stream").setBody("data: "+packet+"\n\ndata: [DONE]\n\n");}});
 }
 JSONObject graph(){var graph=new ScopedIterationProductionTest().nestedGraph();for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if("text-joiner::inside".equals(node.get("id"))){node.put("id","spark-llm::inside");node.getJSONObject("data").getJSONObject("nodeMeta").put("nodeType","spark-llm");node.getJSONObject("data").put("nodeParam",JSONObject.of("modelId",installed.modelId(),"source","openai","domain","fixed-model","template","{{value}}","systemTemplate","固定系统","maxTokens",100));}for(Object input:node.getJSONObject("data").getJSONArray("inputs")){var binding=((JSONObject)input).getJSONObject("schema").getJSONObject("value");if(binding!=null&&binding.get("content") instanceof JSONObject reference&&"text-joiner::inside".equals(reference.get("nodeId")))reference.put("nodeId","spark-llm::inside");}}
  for(Object raw:graph.getJSONArray("edges")){var edge=(JSONObject)raw;for(String key:List.of("sourceNodeId","targetNodeId"))if("text-joiner::inside".equals(edge.get(key)))edge.put(key,"spark-llm::inside");}return graph;}
 @Test void actualNestedModelCallsStayInTheirBatchAndSupplyOnlyTheirOwnCompletedOutputs()throws Exception {
  var version=version(graph());var view=runs.create(version,"python",new JSONObject(),"scoped-model-"+UUID.randomUUID(),300);var task=leases.claim(worker);assertEquals(view.runId(),task.get("runId"));
  var result=ProductionStdioRun.execute(this,task,(action,body)->{
   if(action.equals("operations"))return ordinaryCalls.start(task.getString("runId"),worker,body);
   if(action.startsWith("resources/"))return ordinaryCalls.resource(task.getString("runId"),worker,java.net.URLDecoder.decode(action.substring(10),StandardCharsets.UTF_8),body);
   if(action.startsWith("operations/")&&action.endsWith("/frames"))return ordinaryCalls.frames(task.getString("runId"),worker,action.substring(11,action.length()-7),body);
   if(action.startsWith("operations/")&&action.endsWith("/cancel"))return ordinaryCalls.cancel(task.getString("runId"),worker,action.substring(11,action.length()-7),body);
   throw new AssertionError(action);
  });assertEquals("COMPLETED",result.get("state"));assertEquals(List.of("a","b","c"),requested);
  var run=runMapper.find(task.getString("runId"));var events=new JSONArray();for(var row:runMapper.eventsThrough(run.getId(),0,run.getLastEventSeq(),1000))events.add(JSON.parseObject(row.eventJson()));var values=completed.values(run,task.getJSONObject("dsl"),DataWorkerOperationService.find(task.getJSONObject("dsl"),"node-end::root"),events);assertEquals(JSONArray.of(JSONArray.of("echo=a","echo=b"),JSONArray.of("echo=c")),values.get("answer"));
  String resource=DataWorkerOperationService.find(task.getJSONObject("dsl"),"spark-llm::inside").getJSONObject("data").getJSONObject("nodeParam").getString("modelResourceId");var calls=ordinaryMapper.forRunResource(run.getId(),resource);assertEquals(3,calls.size());assertEquals(Set.of("iteration::outer:0/iteration::inner:0","iteration::outer:0/iteration::inner:1","iteration::outer:1/iteration::inner:0"),calls.stream().map(row->row.getIterationId()).collect(java.util.stream.Collectors.toSet()));assertTrue(calls.stream().allMatch(row->"COMPLETED".equals(row.getState())&&row.getGrantAcquired()==1));
 }
}
