package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.concurrent.*;
import org.springframework.stereotype.Component;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 固定私有Python源码进程，无shell、无用户eval、无继承Provider凭据环境。 */
@Component
public class AgentStepReplayProcess implements AgentStepPorts.ReplayPort {
 private static final int MAX=8*1024*1024;
 private final AgentStepReplayProperties properties;
 public AgentStepReplayProcess(AgentStepReplayProperties properties){this.properties=properties;}
 @Override public String replay(AgentStepPorts.Snapshot snapshot,String transcriptJson){
  var input=JSONObject.of("protocol","paiflow.agent-replay.v1","payload",JSON.parseObject(snapshot.payloadJson()),
   "resources",JSON.parseObject(snapshot.resourcesJson()),"context",JSON.parseObject(snapshot.contextJson()),
   "modelResourceId",snapshot.modelResourceId(),"fixedClockEpoch",snapshot.fixedClock().toEpochMilli()/1000.0,
   "transcript",JSON.parseArray(transcriptJson));
  return execute(input,snapshot.deadline(),"paiflow.agent-replay.v1");
 }
 /** 同一固定私有入口复用原History算法，只接中心固定历史与已重建消息。 */
 public JSONObject compileHistory(JSONObject input,Instant deadline){return JSON.parseObject(execute(input,deadline,"paiflow.history-semantics.v1"));}
 /** 仅复用原变量池校验的失败消息；输入输出都由中心实际原帧重建。 */
 public JSONObject compileNodeFailure(JSONObject input,Instant deadline){return JSON.parseObject(execute(input,deadline,"paiflow.node-failure-semantics.v1"));}
 private String execute(JSONObject input,Instant deadline,String protocol){
  if(!properties.isEnabled())throw error("Agent私有原策略编译器未配置",503);
  Process child=null;ExecutorService io=Executors.newFixedThreadPool(3);
  try{
   Path executable=fixed(properties.getExecutable(),null),entry=fixed(properties.getEntrypoint(),"agent_replay_compiler.py");
   long millis=Math.min(properties.getTimeoutSeconds()*1000L,Duration.between(Instant.now(),deadline).toMillis());
   if(millis<=0||millis>60000)throw error("Agent重放时限无效",409);
   byte[] bytes=input.toJSONString(JSONWriter.Feature.WriteMapNullValue).getBytes(StandardCharsets.UTF_8);
   if(bytes.length>MAX)throw error("Agent重放输入超过预算",413);
   var builder=new ProcessBuilder(executable.toString(),"-I","-X","utf8",entry.toString());
   String systemRoot=builder.environment().get("SystemRoot");builder.environment().clear();
   if(systemRoot!=null)builder.environment().put("SystemRoot",systemRoot);
   builder.directory(entry.getParent().toFile());child=builder.start();final Process process=child;
   Future<byte[]> out=io.submit(()->read(process.getInputStream(),MAX));
   Future<byte[]> err=io.submit(()->read(process.getErrorStream(),65536));
   Future<?> writer=io.submit(()->{try(var stream=process.getOutputStream()){stream.write(bytes);}return null;});
   if(!child.waitFor(millis,TimeUnit.MILLISECONDS)){child.destroyForcibly();throw error("Agent私有原策略重放超时",503);}
   writer.get(1,TimeUnit.SECONDS);byte[] output=out.get(1,TimeUnit.SECONDS);err.get(1,TimeUnit.SECONDS);
   if(child.exitValue()!=0)throw error("Agent私有原策略重放拒绝输入",422);
   String json=new String(output,StandardCharsets.UTF_8);JSONObject result=JSON.parseObject(json);
   if(result==null||!protocol.equals(result.getString("protocol"))||!java.util.Set.of("NEXT","COMPLETE").contains(result.getString("state")))throw error("Agent私有重放协议无效",422);
   RunJsonBoundary.check(result,MAX);return json;
  }catch(com.ruoyi.common.exception.ServiceException known){throw known;}
   catch(Exception failure){throw error("Agent私有重放未得到可信回执",503);}
  finally{if(child!=null&&child.isAlive())child.destroyForcibly();io.shutdownNow();}
 }
 private static Path fixed(String configured,String filename)throws IOException{
  if(configured==null)throw error("Agent私有重放固定路径缺失",503);Path path=Path.of(configured);
  if(!path.isAbsolute()||!Files.isRegularFile(path))throw error("Agent私有重放固定路径无效",503);
  path=path.toRealPath();if(filename!=null&&!path.getFileName().toString().equals(filename))throw error("Agent私有重放入口不匹配",503);return path;
 }
 private static byte[] read(InputStream stream,int max)throws IOException{try(stream){byte[] bytes=stream.readNBytes(max+1);if(bytes.length>max)throw new IOException("replay budget");return bytes;}}
}
