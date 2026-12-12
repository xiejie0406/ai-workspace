package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import static org.mockito.Mockito.*;

class PythonV2HistoryMigrationTest {
 AgentStepReplayProcess compiler(){Path root=Path.of("../../python/paiflow-runtime").toAbsolutePath().normalize();Path python=root.resolve(".venv/Scripts/python.exe");assumeTrue(Files.isRegularFile(python));var p=new AgentStepReplayProperties();p.setEnabled(true);p.setExecutable(python.toString());p.setEntrypoint(root.resolve("worker/agent_replay_compiler.py").toString());p.setTimeoutSeconds(30);return new AgentStepReplayProcess(p);}
 @Test void actualPrivateProcessKeepsOriginalLlmAndAgentDifferentHistoryShapes(){
  var input=JSONObject.of("protocol","paiflow.history-semantics.v1","kind","spark-llm","history",JSONArray.of(JSONObject.of("role","user","content","旧问","content_type","text"),JSONObject.of("role","assistant","content","旧答","content_type","text")),"messages",JSONArray.of(JSONObject.of("role","system","content","系统"),JSONObject.of("role","user","content","当前")),"maxTokens",10000,"rounds",1,"source","openai","domain","fixed");
  var process=compiler();var result=process.compileHistory(input,Instant.now().plusSeconds(40)).getJSONArray("messages");assertEquals(4,result.size());assertEquals("旧答",result.getJSONObject(2).get("content"));assertEquals("text",result.getJSONObject(2).get("content_type"));
  input.put("kind","agent");input.put("messages",JSONArray.of(JSONObject.of("role","user","content","当前")));var agent=process.compileHistory(input,Instant.now().plusSeconds(40)).getJSONArray("messages");assertEquals(3,agent.size());assertEquals(Set.of("role","content"),agent.getJSONObject(1).keySet());
 }
 @Test void v2FrozenWindowUsesSameRealHistorySnapshotAndCannotReselectLaterSource()throws Exception{
  var fixture=new PythonRunHistoryPersistenceTest();fixture.setup();try{
   var run=fixture.run("当前问题","v2-chat");fixture.change(run,n->{var p=n.getJSONObject("data").getJSONObject("nodeParam");p.put("enableChatHistory",false);p.put("enableChatHistoryV2",JSONObject.of("isEnabled",true,"rounds",1));});
   var source=mock(PythonHistoryV2Source.class);var window=JSONArray.of(JSONObject.of("role","user","content","旧问","content_type","text"),JSONObject.of("role","assistant","content","旧答","content_type","text"));when(source.read(eq(run),any())).thenReturn(window);
   var process=spy(compiler());fixture.f.service.useV2(JavaRunHistoryPersistenceTest.provider(source),process);var frozen=fixture.read(run);assertTrue(ToolSchema.same(window,frozen.get("historyV2")));
   when(source.read(eq(run),any())).thenReturn(new JSONArray());assertTrue(ToolSchema.same(frozen,fixture.read(run)));verify(source,times(1)).read(eq(run),any());
   var current=JSONArray.of(JSONObject.of("role","user","content","当前问题"));var messages=fixture.f.service.pythonV2Messages(run,fixture.node(run),current);assertEquals("旧问",messages.getJSONObject(0).get("content"));assertEquals("当前问题",messages.getJSONObject(2).get("content"));
   messages.getJSONObject(0).put("content","不能污染缓存");assertEquals("旧问",fixture.f.service.pythonV2Messages(run,fixture.node(run),current).getJSONObject(0).get("content"));verify(process,times(1)).compileHistory(any(),any());
  }finally{fixture.close();}
 }
}
