package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.ToolMapper;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原插件节点尝试从唯一Tool操作和完整回执推导；没有回执不证明远端停止。 */
final class ToolNodeAttempts {
 private ToolNodeAttempts() {}
 static List<Map<String,Object>> rows(ToolMapper mapper,RunRecord run,JSONObject node,String iteration){
  var all=mapper.runOperations(run.getId(),run.getLeaseId(),run.getAttempt());if(all.size()>1024)throw error("工具尝试读取超过预算",503);
  var task=ModelMessageSources.sourceObject(run.getAssignmentJson());String resource=node.getJSONObject("data").getJSONObject("nodeParam").getString("toolResourceId");var descriptor=task.getJSONObject("resourceSnapshots").getJSONObject(resource);ToolNodeCompiler.descriptor(resource,descriptor);var result=new ArrayList<Map<String,Object>>();
  for(var row:all){var binding=MappedNodeAttempts.binding(row);if(!Objects.equals(node.get("id"),binding.get("nodeId"))||!Objects.equals(iteration,binding.get("iterationId")))continue;
   if(!Objects.equals(run.getId(),row.get("runId"))||!Objects.equals(run.getLeaseId(),row.get("leaseId"))||run.getAttempt()!=((Number)row.get("attempt")).intValue()||!Objects.equals(run.getId(),binding.get("runId"))||!Objects.equals(task.get("dslHash"),binding.get("dslHash"))||!Objects.equals(Long.toString(run.getWorkflowVersionId()),binding.get("workflowVersionId"))||!Objects.equals(resource,row.get("resourceId"))||!Objects.equals(resource,binding.get("resourceId"))||!Objects.equals(descriptor.get("version"),binding.get("resourceVersion")))throw error("工具尝试不属于固定节点资源",403);
   var request=ModelMessageSources.sourceObject((String)row.get("requestJson"));if(!Objects.equals(RunJsonBoundary.hashFull(request),row.get("requestHash"))||NodeRetryPolicy.ordinal(request.get("nodeAttempt"))!=MappedNodeAttempts.ordinal(row)||!Objects.equals(iteration,request.get("iterationId"))||!Objects.equals(node.get("id"),request.get("nodeId")))throw error("工具尝试请求与固定绑定不一致",403);
   result.add(row);
  }return result;
 }
 static String proof(Map<String,Object> row){
  if(!Set.of("COMPLETED","FAILED").contains(row.get("state"))||!(row.get("responseJson") instanceof String receipt)||NodeAttemptLedger.controlFailure((String)row.get("failureKind")))return null;
  var response=ModelMessageSources.sourceObject(receipt);var header=response.getJSONObject("header");Object code=header==null?null:header.get("code");if(!(code instanceof Integer||code instanceof Long))throw error("工具原回执错误码不是准确整数",403);boolean success=((Number)code).longValue()==0;
  if(success?!"COMPLETED".equals(row.get("state"))||row.get("failureKind")!=null:!"FAILED".equals(row.get("state"))||!"provider".equals(row.get("failureKind")))throw error("工具原回执与持久终态不一致",403);
  Object origin=row.get("receiptOrigin");if(!success&&(!(origin instanceof String source)||!source.matches("http-(?:[1-5][0-9]{2}|200-schema):[a-f0-9]{64}")))return null;
  if(origin instanceof String source&&source.startsWith("http-200-schema:")&&(((Number)code).longValue()!=30202||!"tools.read".equals(MappedNodeAttempts.binding(row).get("operation"))))return null;
  return "tool-receipt:"+DataRuntimeCatalog.sha(JSONObject.of("operationId",row.get("id"),"binding",row.get("bindingJson"),"response",receipt,"origin",origin).toJSONString());
 }
 static List<NodeAttemptLedger.Fact> facts(RunRecord run,JSONObject node,List<Map<String,Object>> rows){var result=new ArrayList<NodeAttemptLedger.Fact>();for(var row:rows){String proof=proof(row),state=(String)row.get("state"),kind=(String)row.get("failureKind");if(proof!=null&&"COMPLETED".equals(state)){var response=ModelMessageSources.sourceObject((String)row.get("responseJson"));boolean failed;if("java".equals(run.getEngineProfile()))failed=JavaToolSemantics.nodeFailed(node,response);else try{Object output=JSON.parse(response.getJSONObject("payload").getJSONObject("text").getString("text"));OriginalNodeOutputSchema.validate(node,ToolCompletedSources.project(node,output));failed=false;}catch(com.ruoyi.common.exception.ServiceException invalid){if(!Set.of(403,409).contains(invalid.getCode()))throw invalid;failed=true;}catch(IllegalArgumentException invalid){failed=true;}if(failed){boolean writing="tools.invoke".equals(MappedNodeAttempts.binding(row).get("operation"));state=writing?"EFFECT_UNKNOWN":"FAILED";if(writing)kind="protocol";}}result.add(new NodeAttemptLedger.Fact(MappedNodeAttempts.ordinal(row),(String)row.get("id"),state,proof!=null,proof,false,kind));}return result;}
 static Map<String,Object> latest(RunRecord run,JSONObject node,List<Map<String,Object>> rows){var facts=facts(run,node,rows);if(facts.isEmpty())throw error("工具节点没有实际尝试",403);int last=facts.stream().mapToInt(NodeAttemptLedger.Fact::ordinal).max().orElseThrow();NodeAttemptLedger.requireNext(config(run,node),last,facts);return rows.stream().filter(row->MappedNodeAttempts.ordinal(row)==last).findFirst().orElseThrow();}
 static NodeRetryPolicy.Config config(RunRecord run,JSONObject node){return "java".equals(run.getEngineProfile())?JavaRetrySemantics.config(node):NodeRetryPolicy.python(node);}
}
