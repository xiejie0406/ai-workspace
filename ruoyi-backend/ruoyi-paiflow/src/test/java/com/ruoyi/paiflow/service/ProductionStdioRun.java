package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
/** 同一次原Worker stdio请求交给真实中心服务；不生成许可或模型/工具完成回执。 */
final class ProductionStdioRun {
 interface Additional {JSONObject read(String action,JSONObject body);}
 static JSONObject execute(StaticQuestionAnswerTestFixture fixture,JSONObject task,Additional additional)throws Exception {
  Path root=Path.of("../../.runtime/paiflow-migration-20261206/scoped-run-capture").toAbsolutePath().resolve(task.getString("runId"));Files.createDirectories(root);Path runtime=Path.of("../../python/paiflow-runtime").toAbsolutePath().normalize();Path python=runtime.resolve(".venv/Scripts/python.exe");assertTrue(Files.isRegularFile(python));
  var process=new ProcessBuilder(python.toString(),"-B","-u",runtime.resolve("tests/centre_worker_stdio_bridge.py").toString(),fixture.clock.instant().toString(),root.resolve("worker.json").toString(),"COMPLETED").redirectError(root.resolve("worker.stderr.log").toFile()).start();var reader=Executors.newSingleThreadExecutor();var transcript=new JSONArray();JSONObject result=null;
  try(var input=new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream(),StandardCharsets.UTF_8));var output=new java.io.BufferedWriter(new java.io.OutputStreamWriter(process.getOutputStream(),StandardCharsets.UTF_8))){
   for(int index=0;index<8192;index++){String line=reader.submit(()->input.readLine()).get(45,TimeUnit.SECONDS);if(line==null)break;var request=JSON.parseObject(line);if("result".equals(request.get("type"))){result=request.getJSONObject("result");break;}JSONObject reply;try{var body=request.getJSONObject("body");String path=request.getString("path"),prefix="/internal/paiflow/v1/runs/"+task.getString("runId")+"/";JSONObject response;
    if(path.equals("/internal/paiflow/v1/runs/claim"))response=task;else{assertTrue(path.startsWith(prefix));response=switch(path.substring(prefix.length())){case "lease/verify"->fixture.leases.verify(task.getString("runId"),fixture.worker,body.getString("leaseId"),RunLeaseService.attempt(body));case "execution/begin"->fixture.leases.beginExecution(task.getString("runId"),fixture.worker,body.getString("leaseId"),RunLeaseService.attempt(body));case "heartbeat"->fixture.leases.heartbeat(task.getString("runId"),fixture.worker,body.getString("leaseId"),RunLeaseService.attempt(body));case "events"->fixture.leases.append(task.getString("runId"),fixture.worker,body);case "result"->fixture.leases.result(task.getString("runId"),fixture.worker,body);default->additional.read(path.substring(prefix.length()),body);};}
    reply=JSONObject.of("id",request.get("id"),"status",200,"body",JSONObject.of("code",200,"data",response));
   }catch(ServiceException error){reply=JSONObject.of("id",request.get("id"),"status",error.getCode(),"body",JSONObject.of("code",error.getCode(),"msg",error.getMessage()));}
   transcript.add(JSONObject.of("request",request,"response",reply));output.write(reply.toJSONString(JSONWriter.Feature.WriteMapNullValue));output.newLine();output.flush();}
   assertTrue(process.waitFor(45,TimeUnit.SECONDS));assertEquals(0,process.exitValue(),"见隔离Worker日志");assertNotNull(result);return result;
  }finally{reader.shutdownNow();if(process.isAlive())process.destroyForcibly();Files.writeString(root.resolve("transcript.json"),transcript.toJSONString(JSONWriter.Feature.PrettyFormat,JSONWriter.Feature.WriteMapNullValue));}
 }
}
