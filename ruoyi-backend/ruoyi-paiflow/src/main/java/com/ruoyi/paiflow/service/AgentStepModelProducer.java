package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.AgentStepMapper;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;
import static com.ruoyi.paiflow.service.AgentStepPorts.*;
import static com.ruoyi.paiflow.service.ModelOperationPorts.*;

/** Agent专用私有模型桥：仅消费已落067步骤，不扩大普通LLM调用准入。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentStepModelProducer {
 private final AgentStepMapper mapper;private final ModelRuntimeCatalog catalog;private final ManagedModelRuntime runtime;
 private final ProducerBridge producer;private final org.springframework.beans.factory.ObjectProvider<ParentPort> parents;
 public AgentStepModelProducer(AgentStepMapper mapper,ModelRuntimeCatalog catalog,ManagedModelRuntime runtime,ProducerBridge producer,org.springframework.beans.factory.ObjectProvider<ParentPort> parents){this.mapper=mapper;this.catalog=catalog;this.runtime=runtime;this.producer=producer;this.parents=parents;}
 private ParentPort parent(){var p=parents.getIfAvailable();if(p==null)throw error("Agent父授权端口未装配",503);return p;}
 private ModelRuntimeCatalog.FixedModel model(Snapshot snapshot){return catalog.resolvePinned(snapshot.spaceId(),snapshot.ownerUserId(),snapshot.modelResourceId(),JSON.parseObject(snapshot.resourcesJson()).getJSONObject(snapshot.modelResourceId()));}
 private void verify(Snapshot s,Step step){parent().current(s.operationId(),fresh->{var row=mapper.find(step.stepId());if(!fresh.active()||!fresh.fingerprint().equals(s.fingerprint())||row==null||!Objects.equals(row.get("snapshotHash"),s.fingerprint())||!(row.get("ordinal") instanceof Number ordinal)||ordinal.longValue()!=step.ordinal()||!"DISPATCHING".equals(row.get("state"))||!step.operationId().equals(row.get("operationId"))||!"MODEL".equals(row.get("kind"))||!step.resourceId().equals(s.modelResourceId())||!step.requestJson().equals(row.get("requestJson"))||!step.requestHash().equals(row.get("requestHash")))throw error("Agent模型步骤无正式授权",403);return null;});}
 public void submit(Snapshot snapshot,Step step,Sink sink){
  boolean submitted=false;
  try{
  verify(snapshot,step);var fixed=model(snapshot);var profile=runtime.profile(fixed);ManagedModelRuntime.scope(profile,snapshot.ownerUserId(),snapshot.spaceId());
  if(!profile.isInvocationAllowed()||!producer.available(fixed))throw error("Agent模型生产用途未批准",503);
  var options=JSON.parseObject(snapshot.modelOptionsJson());RunJsonBoundary.fields(options,Set.of("temperature","maxTokens","topK","patchId","respFormat","searchDisable","extraParams"),Set.of());
  long tokens=integer(options.get("maxTokens"),1,profile.getMaxTokens(),"Agent模型输出预算");
  var extra=options.getJSONObject("extraParams");if(extra==null)throw error("Agent模型固定额外参数缺失",409);
  Set<String> permitted=Set.of("temperature","top_p","max_tokens","presence_penalty","frequency_penalty","seed","stop","n","response_format","stream_options","logprobs","top_logprobs","user","max_completion_tokens","reasoning_effort","store","metadata","audio","modalities","prediction","service_tier");
  if(!permitted.containsAll(extra.keySet()))throw error("Agent模型额外参数不能覆盖消息/资源或另设未授权工具协议",403);
  if(extra.containsKey("n"))integer(extra.get("n"),1,1,"Agent模型choice数");
  for(String key:List.of("max_tokens","max_completion_tokens"))if(extra.containsKey(key))integer(extra.get(key),1,profile.getMaxTokens(),"Agent模型实际输出上限");
  parent().current(snapshot.operationId(),s->{long calls=mapper.list(s.operationId()).stream().filter(r->"MODEL".equals(r.get("kind"))).count();if(calls>s.maxModelCalls()||mapper.modelCalls(s.runId(),s.modelResourceId())>profile.getMaxCalls())throw error("Agent模型用途次数预算耗尽",429);if(new AgentStepModelBudget(mapper).reserved(s.runId(),s.modelResourceId(),fixed.provider(),profile.getProviderDefaultMaxTokens(),JSON.parseObject(s.resourcesJson()))>profile.getMaxTokens())throw error("Agent模型全运行token预留预算耗尽",429);return null;});
  var requested=JSON.parseObject(step.requestJson());RunJsonBoundary.fields(requested,Set.of("model","messages","stream"),Set.of());
  if(!fixed.domain().equals(requested.getString("model"))||!Boolean.TRUE.equals(requested.get("stream"))||!(requested.get("messages") instanceof JSONArray))throw error("Agent原策略模型请求与固定资源不符",409);
  var parameters=JSONObject.of("provider",fixed.provider(),"modelName",fixed.domain(),"mode","chat","messages",requested.get("messages"),"options",options);
  String encoded=canonical(parameters,profile.getMaxRequestBytes());String grantId="agent-model:"+step.stepId();
  var binding=JSONObject.of("agentOperationId",snapshot.operationId(),"agentStepId",step.stepId(),"requestHash",step.requestHash());
  Instant deadline=step.deadline().isBefore(Instant.now().plusSeconds(profile.getTimeoutSeconds()))?step.deadline():Instant.now().plusSeconds(profile.getTimeoutSeconds());
  var grant=new PrivateGrant(step.stepId(),grantId,UUID.randomUUID().toString(),binding,encoded,sha(encoded),canonical(options,REQUEST_BYTES),deadline,runtime.resolve(fixed),"","python");
  verify(snapshot,step);submitted=true;var ack=producer.submit(grant,callbacks(snapshot,step,sink,fixed.provider()));
  if(ack==null||!ack.accepted()||!step.stepId().equals(ack.operationId())||!grantId.equals(ack.grantId()))sink.uncertain("DISPATCH_UNCERTAIN",true);
  }catch(RuntimeException rejected){sink.uncertain(submitted?"DISPATCH_UNCERTAIN":"PROVIDER_UNCERTAIN",submitted);}
 }
 private ProducerCallbacks callbacks(Snapshot snapshot,Step step,Sink sink,String provider){return new ProducerCallbacks(){
  private JSONObject ack(PrivateGrant g){return g.binding();}
  public JSONObject assertActive(PrivateGrant g){verify(snapshot,step);var current=model(snapshot);var p=runtime.profile(current);ManagedModelRuntime.scope(p,snapshot.ownerUserId(),snapshot.spaceId());if(!p.isInvocationAllowed()||!runtime.available(current)||!sink.active())throw error("Agent模型调用已撤权或关闭",403);var a=ack(g);a.put("active",true);return a;}
  public JSONObject commitFrame(PrivateGrant g,long seq,JSONObject raw){verify(snapshot,step);if(privateContent(raw,g.privateMaterial()))throw error("Agent模型原帧含私有运行材料",403);String encoded=canonical(raw,FRAME_BYTES);ModelProviderWire.facts(provider,raw,"python",JSON.parseObject(snapshot.modelOptionsJson()));
   parent().current(snapshot.operationId(),s->{var frames=mapper.frames(step.stepId());if(seq<=frames.size()){if(!encoded.equals(frames.get((int)seq-1).get("rawJson")))throw error("Agent模型原帧冲突",409);}else{if(seq!=frames.size()+1||seq>MAX_FRAMES||frames.stream().mapToInt(r->((String)r.get("rawJson")).getBytes(java.nio.charset.StandardCharsets.UTF_8).length).sum()+encoded.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>STREAM_BYTES)throw error("Agent模型原帧预算/顺序无效",413);mapper.frame(step.stepId(),seq,encoded,sha(encoded));}return null;});
   var a=ack(g);a.putAll(JSONObject.of("accepted",true,"seq",seq,"lastSeq",seq,"done",false,"state","RUNNING"));return a;}
  public JSONObject finishStream(PrivateGrant g,long last,long finish,String reason){
   List<Map<String,Object>> frames=parent().current(snapshot.operationId(),s->{var values=mapper.frames(step.stepId());if(values.size()!=last||finish<1||finish>last)throw error("Agent模型结束帧未落账",409);var facts=ModelProviderWire.facts(provider,JSON.parseObject((String)values.get((int)finish-1).get("rawJson")),"python",JSON.parseObject(snapshot.modelOptionsJson()));if(!Objects.equals(reason,facts.finish()))throw error("Agent模型原结束事实不符",409);return values;});
   var normalized=new JSONArray();for(var frame:frames)normalized.add(normalize(provider,JSON.parseObject((String)frame.get("rawJson")),JSON.parseObject(step.requestJson()).getString("model")));
   String proof="agent-model-finish:"+sha(step.stepId()+":"+last+":"+finish+":"+canonical(normalized,STREAM_BYTES));
   sink.complete(new Receipt(canonical(JSONObject.of("frames",normalized),STREAM_BYTES),proof));
   var a=ack(g);a.putAll(JSONObject.of("accepted",true,"seq",last,"lastSeq",last,"finishSeq",finish,"done",true,"state","stop".equals(reason)?"COMPLETED":"FAILED","failureKind","stop".equals(reason)?null:"provider"));return a;
  }
  public JSONObject confirmStop(PrivateGrant g,StopEvidence evidence){sink.uncertain("CANCEL_UNCONFIRMED",true);throw error("模型供应商未提供物理停止查询协议",503);}
  public void recordFailure(PrivateGrant g,FailureFacts facts){sink.uncertain("PROVIDER_UNCERTAIN",facts.sendAttempted());}
 };}
 static JSONObject normalize(String provider,JSONObject raw,String model){if("openai".equals(provider))return raw;var header=raw.getJSONObject("header");if(header.getIntValue("code")!=0)throw error("Agent模型返回失败帧",502);var payload=raw.getJSONObject("payload");var choices=payload.getJSONObject("choices");var text=choices.getJSONArray("text");String content="",reasoning="";if(text!=null&&!text.isEmpty()){var first=text.getJSONObject(0);content=first.getString("content","");reasoning=first.getString("reasoning_content","");}var usage=payload.getJSONObject("usage");return JSONObject.of("id",header.getString("sid",""),"object","chat.completion.chunk","created",0,"model",model,"choices",JSONArray.of(JSONObject.of("index",0,"delta",JSONObject.of("content",content,"reasoning_content",reasoning),"finish_reason",header.getIntValue("status")==2?"stop":null)),"usage",usage==null?null:usage.get("text"));}
 public StopResult stop(Snapshot snapshot,Step step){var stopped=producer.stop(step.stepId(),"agent-model:"+step.stepId(),"agent-parent-closed");return new StopResult(stopped.stopped(),stopped.proofId());}
 static boolean privateContent(Object value,PrivateMaterial material){if(value instanceof String text){String decoded=text;for(int round=0;round<3;round++){for(String secret:new String[]{material.apiKey(),material.baseUrl(),material.credentialRef(),material.appId(),material.apiSecret()})if(secret!=null&&!secret.isEmpty()&&decoded.contains(secret))return true;var matcher=java.util.regex.Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(decoded);var result=new StringBuffer();while(matcher.find())matcher.appendReplacement(result,java.util.regex.Matcher.quoteReplacement(String.valueOf((char)Integer.parseInt(matcher.group(1),16))));matcher.appendTail(result);String next=result.toString().replace("\\\\","\\");if(next.equals(decoded))break;decoded=next;}return false;}if(value instanceof Map<?,?> map){for(var entry:map.entrySet())if(privateContent(entry.getKey(),material)||privateContent(entry.getValue(),material))return true;}if(value instanceof List<?> list)for(Object item:list)if(privateContent(item,material))return true;return false;}
}
