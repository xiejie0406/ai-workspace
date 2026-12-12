package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.nio.file.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import static com.ruoyi.paiflow.service.AgentStepPorts.*;
class AgentStepReplayProcessTest {
 @Test void actualIsolatedPythonFactoryProducesFixedModelDecisionAndCenterChecksItsBytes(){
  Path root=Path.of("../../python/paiflow-runtime").toAbsolutePath().normalize();Path python=root.resolve(".venv/Scripts/python.exe");assumeTrue(Files.isRegularFile(python),"现有Windows原Pydantic环境不可用，不替代安装依赖");
  var props=new AgentStepReplayProperties();props.setEnabled(true);props.setExecutable(python.toString());props.setEntrypoint(root.resolve("worker/agent_replay_compiler.py").toString());props.setTimeoutSeconds(30);
  var payload=JSONObject.of("model_config",JSONObject.of("domain","fixed"),"instruction",JSONObject.of("reasoning","think","answer","answer"),"plugin",JSONObject.of("tools",new JSONArray(),"mcp_server_ids",new JSONArray(),"mcp_server_urls",new JSONArray(),"workflow_ids",new JSONArray(),"knowledge",new JSONArray()),"messages",JSONArray.of(JSONObject.of("role","user","content","hello")),"stream",true,"max_loop_count",2);
  var snapshot=new Snapshot("op","run","lease",1,"node",null,7,42,"fingerprint",payload.toJSONString(),"{\"agent\":{\"dependencySelections\":{}}}","model","{}","{\"runId\":\"run\",\"operationId\":\"op\",\"agentResourceId\":\"agent\"}",Instant.parse("2023-11-14T22:13:20Z"),Instant.now().plusSeconds(60),10,3,true);
  var output=JSON.parseObject(new AgentStepReplayProcess(props).replay(snapshot,"[]"));assertEquals("NEXT",output.getString("state"));var next=output.getJSONObject("next");assertEquals("MODEL",next.getString("kind"));assertEquals(ModelOperationJson.sha(next.getString("requestCanonical")),next.getString("requestHash"));assertTrue(next.getJSONObject("request").getJSONArray("messages").getJSONObject(0).getString("content").contains("2023-11-14 22:13:20"));
 }
 @Test void absentConfigurationIsExplicitlyUnavailable(){var process=new AgentStepReplayProcess(new AgentStepReplayProperties());assertThrows(RuntimeException.class,()->process.replay(null,"[]"));}
}
