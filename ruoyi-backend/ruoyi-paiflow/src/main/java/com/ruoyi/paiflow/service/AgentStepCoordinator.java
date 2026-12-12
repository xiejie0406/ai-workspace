package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.AgentStepMapper;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;
import static com.ruoyi.paiflow.service.AgentStepPorts.*;

/** 真实回执→原策略重放→唯一下一能力。数据库提交后才派发，未知结果永不重发。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentStepCoordinator {
 private final AgentStepMapper mapper;private final ObjectProvider<ParentPort> parents;
 private final ObjectProvider<CapabilityPort> capabilities;private final ReplayPort replay;
 public AgentStepCoordinator(AgentStepMapper mapper,ObjectProvider<ParentPort> parents,ObjectProvider<CapabilityPort> capabilities,ReplayPort replay){this.mapper=mapper;this.parents=parents;this.capabilities=capabilities;this.replay=replay;}
 private ParentPort parent(){var p=parents.getIfAvailable();if(p==null)throw error("Agent父运行授权端口未装配",503);return p;}
 private CapabilityPort capability(){var p=capabilities.getIfAvailable();if(p==null)throw error("Agent受控能力执行端口未装配",503);return p;}
 private record View(Snapshot snapshot,List<Map<String,Object>> rows,String transcript,String hash){}
 private View view(Snapshot snapshot){var rows=mapper.list(snapshot.operationId());var tape=new JSONArray();for(var row:rows){if(!"COMPLETED".equals(row.get("state")))break;tape.add(JSONObject.of("kind",row.get("kind"),"resourceId",row.get("resourceId"),"requestHash",row.get("requestHash"),"result",JSON.parse((String)row.get("resultJson"))));}String encoded=canonical(tape,STREAM_BYTES);return new View(snapshot,rows,encoded,sha(encoded));}
 public JSONObject progress(String operationId){return parent().current(operationId,s->publicProgress(view(s)));}
 private JSONObject publicProgress(View v){String state=v.rows().isEmpty()?"READY":String.valueOf(v.rows().get(v.rows().size()-1).get("state"));return JSONObject.of("operationId",v.snapshot().operationId(),"ordinal",v.rows().size(),"transcriptHash",v.hash(),"state",state);}
 public JSONObject advance(Command command){View initial=parent().authorized(command,s->{View v=view(s);if(command.expectedOrdinal()!=v.rows().size()||!Objects.equals(command.transcriptHash(),v.hash()))throw error("Agent步骤游标已变化",409);return v;});return advance(initial);}
 public JSONObject advanceCurrent(String operationId){return advance(parent().current(operationId,this::view));}
 private JSONObject advance(View initial){
  Snapshot s=initial.snapshot();if(!s.active()||!s.deadline().isAfter(Instant.now()))throw error("Agent父运行已关闭",409);
  if(initial.rows().stream().anyMatch(r->!"COMPLETED".equals(r.get("state"))))return publicProgress(initial);
  capability(); // 未装配不能落一个永远无生产端的DISPATCHING。
  JSONObject output=JSON.parseObject(replay.replay(s,initial.transcript()));
  if(output.getLongValue("ordinal")!=initial.rows().size())throw error("Agent原策略步骤顺序不符",422);
  if("COMPLETE".equals(output.getString("state"))){parent().current(s.operationId(),fresh->{check(initial,view(fresh));if(!fresh.active())throw error("Agent父运行已关闭",409);parent().complete(fresh,output.toJSONString(JSONWriter.Feature.WriteMapNullValue));return null;});return JSONObject.of("state","COMPLETE","operationId",s.operationId());}
  RunJsonBoundary.fields(output,Set.of("protocol","state","ordinal","next"),Set.of());
  var next=output.getJSONObject("next");RunJsonBoundary.fields(next,Set.of("kind","resourceId","request","requestHash","requestCanonical"),Set.of());
  String kind=text(next.get("kind"),16,"Agent能力"),resource=text(next.get("resourceId"),512,"Agent固定资源"),hash=text(next.get("requestHash"),64,"Agent请求摘要");
  if(!Set.of("MODEL","TOOL","MCP","WORKFLOW","KNOWLEDGE").contains(kind)||!hash.matches("[a-f0-9]{64}"))throw error("Agent原策略能力不合法",422);
  String request=next.getString("requestCanonical");
  if(request==null||request.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>REQUEST_BYTES||!sha(request).equals(hash)||!canonical(JSON.parse(request),REQUEST_BYTES).equals(canonical(next.get("request"),REQUEST_BYTES)))throw error("Agent原策略请求字节/语义摘要不匹配",422);
  Step step=parent().current(s.operationId(),fresh->{View current=view(fresh);check(initial,current);if(!fresh.active())throw error("Agent父运行已关闭",409);
   if(fresh.maxSteps()<1||fresh.maxSteps()>256||current.rows().size()>=fresh.maxSteps())throw error("Agent步骤预算耗尽",429);
   if(kind.equals("MODEL")&&current.rows().stream().filter(r->"MODEL".equals(r.get("kind"))).count()>=fresh.maxModelCalls())throw error("Agent模型调用预算耗尽",429);
   if(!JSON.parseObject(fresh.resourcesJson()).containsKey(resource)||kind.equals("MODEL")&&!resource.equals(fresh.modelResourceId()))throw error("Agent能力不属于固定闭包",403);
   String id=UUID.randomUUID().toString();var row=new HashMap<String,Object>();row.put("stepId",id);row.put("operationId",fresh.operationId());row.put("ordinal",current.rows().size());row.put("kind",kind);row.put("resourceId",resource);row.put("requestJson",request);row.put("requestHash",hash);row.put("snapshotHash",fresh.fingerprint());row.put("transcriptHash",initial.hash());mapper.insert(row);
   return new Step(id,fresh.operationId(),current.rows().size(),kind,resource,request,hash,fresh.deadline());});
  try{capability().submit(s,step,sink(s,step));}catch(RuntimeException failure){unknown(s,step,"DISPATCH_UNCERTAIN");}
  return progress(s.operationId());
 }
 private static void check(View before,View after){if(!Objects.equals(before.snapshot().fingerprint(),after.snapshot().fingerprint())||before.rows().size()!=after.rows().size()||!before.hash().equals(after.hash()))throw error("Agent真实步骤或父快照已变化",409);}
 private Sink sink(Snapshot s,Step step){return new Sink(){
  public boolean active(){try{return parent().current(s.operationId(),fresh->fresh.active()&&fresh.deadline().isAfter(Instant.now())&&fresh.fingerprint().equals(s.fingerprint())&&"DISPATCHING".equals(mapper.find(step.stepId()).get("state")));}catch(RuntimeException denied){return false;}}
  public void complete(Receipt receipt){parent().current(s.operationId(),fresh->{if(!fresh.fingerprint().equals(s.fingerprint()))throw error("Agent父快照已变化",409);proof(receipt.stopProofId());Object result=JSON.parse(receipt.resultJson());RunJsonBoundary.check(result,STREAM_BYTES);String encoded=canonical(result,STREAM_BYTES);var row=mapper.find(step.stepId());if("COMPLETED".equals(row.get("state"))){if(!encoded.equals(row.get("resultJson"))||!receipt.stopProofId().equals(row.get("stopProofId")))throw error("Agent真实回执冲突",409);return null;}if(mapper.complete(step.stepId(),encoded,receipt.stopProofId())!=1)throw error("Agent能力已关闭或结果未知",409);return null;});}
  public void uncertain(String kind,boolean attempted){if(attempted)unknown(s,step,kind);else parent().current(s.operationId(),fresh->{mapper.notDispatched(step.stepId(),"agent-not-dispatched:"+sha(step.stepId()+":"+step.requestHash()));return null;});}
 };}
 private void unknown(Snapshot s,Step step,String kind){parent().current(s.operationId(),fresh->{mapper.unknown(step.stepId(),Set.of("DISPATCH_UNCERTAIN","PROVIDER_UNCERTAIN","CANCEL_UNCONFIRMED","PROTOCOL_INVALID").contains(kind)?kind:"PROVIDER_UNCERTAIN");return null;});}
 public JSONObject stopCurrent(String operationId){View v=parent().current(operationId,this::view);if(v.snapshot().active())throw error("须先关闭Agent父执行门再停止子能力",409);boolean all=true;for(var r:v.rows()){
   if(Set.of("COMPLETED","CANCELLED","FAILED").contains(r.get("state"))){try{proof((String)r.get("stopProofId"));}catch(RuntimeException invalid){all=false;}continue;}
   Step step=new Step((String)r.get("stepId"),operationId,((Number)r.get("ordinal")).longValue(),(String)r.get("kind"),(String)r.get("resourceId"),(String)r.get("requestJson"),(String)r.get("requestHash"),v.snapshot().deadline());
   try{StopResult stopped=capability().stop(v.snapshot(),step);if(!stopped.stopped()){all=false;continue;}proof(stopped.proofId());parent().current(operationId,s->{mapper.stopped(step.stepId(),stopped.proofId());return null;});}catch(RuntimeException unknown){all=false;}
  }var facts=new JSONArray();for(var row:mapper.list(operationId))facts.add(JSONObject.of("id",row.get("stepId"),"ordinal",row.get("ordinal"),"state",row.get("state"),"requestHash",row.get("requestHash"),"resultHash",row.get("resultJson")==null?null:sha((String)row.get("resultJson")),"stopProofId",row.get("stopProofId")));return JSONObject.of("stopped",all,"proofId",all?"agent-steps:"+sha(operationId+":"+v.hash()+":"+canonical(facts,STREAM_BYTES)):null);
 }
 private static void proof(String proof){if(proof==null||!proof.matches("[A-Za-z0-9_.:-]{1,190}:[a-f0-9]{64}"))throw error("Agent能力缺少权威停止证明",409);}
}
