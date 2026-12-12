package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.AgentStepPorts.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;

/** 仅067已登记原策略decision可派发，全部实际回执仍回写唯一067账本。 */
@Primary @Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentStepCapability implements CapabilityPort {
 private final AgentStepMapper mapper;private final ToolMapper tools;private final ObjectProvider<ParentPort> parents;
 private final ObjectProvider<AgentStepModelProducer> models;private final ObjectProvider<AgentStepWorkflowPort> workflows;
 private final ObjectProvider<ToolRuntimeCatalog> toolCatalog;private final ObjectProvider<ManagedToolProducer> toolProducers;
 private final AgentDependencyCatalog dependencies;private final ManagedMcpClient mcps;
 private final ObjectProvider<KnowledgeRuntimeCatalog> knowledge;private final ObjectProvider<KnowledgeOriginalIndexPort> indexes;
 private final PlatformExecutionIdentity identities;
 public AgentStepCapability(AgentStepMapper mapper,ToolMapper tools,ObjectProvider<ParentPort> parents,ObjectProvider<AgentStepModelProducer> models,ObjectProvider<AgentStepWorkflowPort> workflows,ObjectProvider<ToolRuntimeCatalog> toolCatalog,ObjectProvider<ManagedToolProducer> toolProducers,AgentDependencyCatalog dependencies,ManagedMcpClient mcps,ObjectProvider<KnowledgeRuntimeCatalog> knowledge,ObjectProvider<KnowledgeOriginalIndexPort> indexes,PlatformExecutionIdentity identities){this.mapper=mapper;this.tools=tools;this.parents=parents;this.models=models;this.workflows=workflows;this.toolCatalog=toolCatalog;this.toolProducers=toolProducers;this.dependencies=dependencies;this.mcps=mcps;this.knowledge=knowledge;this.indexes=indexes;this.identities=identities;}
 private static <T>T port(ObjectProvider<T> provider){T value=provider.getIfAvailable();if(value==null)throw error("Agent准确能力生产端未装配",503);return value;}
 private Snapshot verify(Snapshot expected,Step step,boolean active){return port(parents).current(expected.operationId(),s->{var row=mapper.find(step.stepId());if(row==null||!Objects.equals(row.get("snapshotHash"),s.fingerprint())||!(row.get("ordinal") instanceof Number ordinal)||ordinal.longValue()!=step.ordinal()||!s.fingerprint().equals(expected.fingerprint())||!step.operationId().equals(s.operationId())||!step.operationId().equals(row.get("operationId"))||!step.kind().equals(row.get("kind"))||!step.resourceId().equals(row.get("resourceId"))||!step.requestJson().equals(row.get("requestJson"))||!step.requestHash().equals(row.get("requestHash"))||active&&(!s.active()||!s.deadline().isAfter(Instant.now())||!"DISPATCHING".equals(row.get("state"))))throw error("Agent能力缺少当前唯一已登记步骤",403);return s;});}
 @Override public void submit(Snapshot snapshot,Step step,Sink sink){boolean sent=false;try{
  verify(snapshot,step,true);
  if("MODEL".equals(step.kind())){port(models).submit(snapshot,step,sink);return;}
  if("WORKFLOW".equals(step.kind())){port(workflows).submit(snapshot,step,sink);return;}
  var request=JSON.parseObject(step.requestJson());var descriptor=JSON.parseObject(snapshot.resourcesJson()).getJSONObject(step.resourceId());if(descriptor==null)throw error("Agent能力不属于真实固定资源闭包",403);
  if("TOOL".equals(step.kind())){
   RunJsonBoundary.fields(request,Set.of("actionInput","legacyPayload"),Set.of());var fixed=port(toolCatalog).resolvePinned(snapshot.spaceId(),snapshot.ownerUserId(),step.resourceId(),descriptor);var profile=port(toolCatalog).profile(fixed,snapshot.ownerUserId());var payload=request.getJSONObject("legacyPayload");validateTool(payload,descriptor);validateToolInputs(payload,fixed);
   port(parents).current(snapshot.operationId(),s->{if(mapper.capabilityCalls(s.runId(),"TOOL",step.resourceId())+tools.countResourceOperations(s.runId(),step.resourceId())>profile.getMaxCalls())throw error("Agent工具全运行调用预算耗尽",429);return null;});
   if(!sink.active())throw error("Agent工具发送门已关闭",409);sent=true;var result=port(toolProducers).invoke(fixed,snapshot.ownerUserId(),payload,()->{try{verify(snapshot,step,true);port(toolCatalog).resolvePinned(snapshot.spaceId(),snapshot.ownerUserId(),step.resourceId(),descriptor);return sink.active();}catch(RuntimeException denied){return false;}},snapshot.deadline());
   if(result.response()==null){sink.uncertain("PROVIDER_UNCERTAIN",result.sendAttempted());return;}guardToolReceipt(result.response());complete(step,sink,result.response());return;
  }
  if("MCP".equals(step.kind())){
   RunJsonBoundary.fields(request,Set.of("mcp_server_id","tool_name","tool_args","sid"),Set.of());if(!Objects.equals(request.get("mcp_server_id"),descriptor.get("legacyServerId"))||!Objects.equals(request.get("sid"),snapshot.runId()))throw error("Agent MCP原调用标识偏离固定步骤",409);
   var profile=identities.asUser(snapshot.ownerUserId(),()->dependencies.mcpProfile(snapshot.spaceId(),snapshot.ownerUserId(),descriptor));String name=request.getString("tool_name");var schema=descriptor.getJSONArray("tools").stream().filter(raw->raw instanceof JSONObject o&&Objects.equals(o.get("name"),name)).map(raw->(JSONObject)raw).toList();if(schema.size()!=1)throw error("Agent MCP工具不属于固定准确schema",403);ToolJsonSchema.validate(request.getJSONObject("tool_args"),schema.get(0).getJSONObject("inputSchema"),null,"Agent MCP参数");
   var payload=JSON.parseObject(step.requestJson());payload.put("mcp_server_url",profile.getServerUrl());sent=true;var result=mcps.invokeAgent(profile,payload,remaining(snapshot),()->{try{verify(snapshot,step,true);identities.asUser(snapshot.ownerUserId(),()->dependencies.mcpProfile(snapshot.spaceId(),snapshot.ownerUserId(),descriptor));return sink.active();}catch(RuntimeException denied){return false;}});
   if(!result.knownClosed()||result.originalPacket()==null){sink.uncertain("PROVIDER_UNCERTAIN",result.sendAttempted());return;}complete(step,sink,result.originalPacket());return;
  }
  if("KNOWLEDGE".equals(step.kind())){
   RunJsonBoundary.fields(request,Set.of("query","topN","scoreThreshold","ragType","match"),Set.of());var match=request.getJSONObject("match");if(match==null||!ToolSchema.same(match.get("repo_ids"),descriptor.get("repoIds"))||!ToolSchema.same(match.get("doc_ids"),descriptor.get("docIds")==null?new JSONArray():descriptor.get("docIds"))||!Objects.equals(request.get("ragType"),descriptor.get("provider")))throw error("Agent知识请求偏离固定索引范围",403);
   port(knowledge).resolvePinned(snapshot.spaceId(),snapshot.ownerUserId(),step.resourceId(),descriptor);long top=integer(request.get("topN"),1,5,"Agent知识topK");if(!(request.get("query") instanceof String query)||query.length()>8000||!(request.get("scoreThreshold") instanceof Number score)||!Double.isFinite(score.doubleValue())||score.doubleValue()<0||score.doubleValue()>1)throw error("Agent知识查询/阈值无效",422);
   var payload=JSONObject.of("query",request.get("query"),"topN",top,"ragType",descriptor.get("provider"),"match",JSONObject.of("repoId",descriptor.get("repoIds"),"docIds",descriptor.get("docIds"),"flowId",descriptor.get("flowId"),"threshold",request.get("scoreThreshold")),"history",new JSONArray());verify(snapshot,step,true);if(!sink.active())throw error("Agent知识发送门已关闭",409);sent=true;var packet=port(indexes).queryOriginal(payload,remaining(snapshot));if(packet.getIntValue("code")==0)KnowledgeWorkerOperationService.validateReply(packet,descriptor);else RunJsonBoundary.check(packet,2*1024*1024);complete(step,sink,packet);return;
  }
  throw error("Agent能力类型未迁入",503);
 }catch(RuntimeException failure){sink.uncertain("PROVIDER_UNCERTAIN",sent);}}
 private static int remaining(Snapshot snapshot){long seconds=Duration.between(Instant.now(),snapshot.deadline()).getSeconds();if(seconds<1)throw error("Agent能力父截止已到",409);return (int)Math.min(60,seconds);}
 private static void complete(Step step,Sink sink,JSONObject packet){RunJsonBoundary.check(packet,STREAM_BYTES);String json=canonical(packet,STREAM_BYTES);sink.complete(new Receipt(json,"agent-http-receipt:"+sha(step.stepId()+":"+step.requestHash()+":"+json)));}
 static void validateTool(JSONObject payload,JSONObject descriptor){if(payload==null)throw error("Agent工具原正文缺失",422);RunJsonBoundary.fields(payload,Set.of("header","parameter","payload"),Set.of());var p=payload.getJSONObject("parameter");if(p==null||!Objects.equals(p.get("tool_id"),descriptor.get("pluginId"))||!Objects.equals(p.get("version"),descriptor.get("legacyVersion"))||!Objects.equals(p.get("operation_id"),descriptor.get("operationId")))throw error("Agent工具准确operation/版本不符",409);var message=payload.getJSONObject("payload").getJSONObject("message");if(message==null)throw error("Agent工具原message缺失",422);for(String field:message.keySet()){if(!Set.of("header","query","body","path").contains(field))throw error("Agent工具原参数位置无效",422);ToolSchema.decode(message.get(field));}RunJsonBoundary.check(payload,REQUEST_BYTES);}
 static void guardToolReceipt(JSONObject response){RunJsonBoundary.check(response,REQUEST_BYTES);var payload=response.getJSONObject("payload");var text=payload==null?null:payload.getJSONObject("text");if(text!=null&&text.get("text") instanceof String encoded&&!encoded.isEmpty())RunJsonBoundary.check(JSON.parse(encoded),REQUEST_BYTES);}
 static void validateToolInputs(JSONObject payload,ToolRuntimeCatalog.Fixed fixed){var api=fixed.configuration().getJSONObject("openApiSchema");var op=ToolSchema.operations(api).get(fixed.descriptor().getString("operationId"));var message=payload.getJSONObject("payload").getJSONObject("message");var parameters=op.schema().getJSONArray("parameters");if(parameters!=null)for(Object raw:parameters){var parameter=(JSONObject)raw;String position=parameter.getString("in"),name=parameter.getString("name");var values=message.containsKey(position)?ToolSchema.decode(message.get(position)):new JSONObject();Object value=values.get(name);if(Boolean.TRUE.equals(parameter.get("required"))||value!=null)ToolJsonSchema.validate(value,parameter.getJSONObject("schema"),api,position+"/"+name);}var body=op.schema().getJSONObject("requestBody");if(body!=null){var schema=body.getJSONObject("content").getJSONObject("application/json").getJSONObject("schema");ToolJsonSchema.validate(message.containsKey("body")?ToolSchema.decode(message.get("body")):new JSONObject(),schema,api,"Agent工具body");}}
 @Override public StopResult stop(Snapshot snapshot,Step step){verify(snapshot,step,false);if("MODEL".equals(step.kind()))return port(models).stop(snapshot,step);if("WORKFLOW".equals(step.kind()))return port(workflows).stop(snapshot,step);return new StopResult(false,null);}
}
