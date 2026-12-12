package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.RunMapper;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原Spark图片消息的中心字节边界；正式账本保留对象引用，私有出口才编码图片。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ModelImageSources {
 private com.ruoyi.paiflow.mapper.ModelOperationMapper operations;
 @org.springframework.beans.factory.annotation.Autowired public void useOperations(com.ruoyi.paiflow.mapper.ModelOperationMapper value){operations=value;}
 private final ObjectProvider<ConversationAttachmentService> files;private final RunMapper runs;private final PlatformExecutionIdentity identities;
 public ModelImageSources(ObjectProvider<ConversationAttachmentService> files,RunMapper runs,PlatformExecutionIdentity identities){this.files=files;this.runs=runs;this.identities=identities;}
 private ConversationAttachmentService files(){var value=files.getIfAvailable();if(value==null)throw error("模型图片私有对象端口未装配",503);return value;}
 static boolean imageNode(JSONObject node){var p=node.getJSONObject("data").getJSONObject("nodeParam");return "spark-llm".equals(ModelNodeSemantics.type(node))&&"xinghuo".equals(p.get("source"))&&Set.of("image","imagev3").contains(p.getString("domain",""));}
 static String checked(Object raw){if(!(raw instanceof String reference)||!reference.matches("paiflow-file:[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}"))throw error("模型图片须为中心固定对象引用",403);return reference;}
 static boolean dynamic(JSONObject node){var inputs=node.getJSONObject("data").getJSONArray("inputs");if(inputs==null)return false;for(Object raw:inputs){var field=(JSONObject)raw;if(!"SYSTEM_IMAGE".equals(field.get("name")))continue;var schema=field.getJSONObject("schema");var value=schema==null?null:schema.getJSONObject("value");var content=value==null?null:value.getJSONObject("content");return value!=null&&"ref".equals(value.get("type"))&&(content==null||!content.getString("nodeId","").startsWith("node-start::"));}return false;}
 /** 动态图片在真实完成来源核对后逐次冻结，元信息和许可一起进入唯一模型账本。 */
 public JSONObject freezeCall(RunRecord run,JSONObject node,Map<String,Object> values,String iterationId){
  if(!imageNode(node)||values.get("SYSTEM_IMAGE")==null||"".equals(values.get("SYSTEM_IMAGE")))throw error("逐次图片缺少准确模型输入",409);
  String reference=checked(values.get("SYSTEM_IMAGE"));var fixed=identities.asUser(run.getOwnerUserId(),()->files().freezeForModel(run.getSpaceId(),run.getOwnerUserId(),run.getWorkflowVersionId(),reference));
  return JSONObject.of("nodeId",node.get("id"),"iterationId",iterationId,"reference",reference,"file",fixed);
 }
 public void requireCall(ModelOperationPorts.CallCandidate candidate){
  if(candidate.imageSourcesJson()==null)return;var run=runs.find(candidate.runId());if(run==null||!Objects.equals(run.getLeaseId(),candidate.leaseId())||!Objects.equals(run.getAttempt(),candidate.attempt())||run.getOwnerUserId()!=candidate.ownerUserId()||run.getSpaceId()!=candidate.spaceId()||run.getWorkflowVersionId()!=candidate.workflowVersionId())throw error("逐次图片运行归属已变化",409);
  var node=ModelMessageSources.sourceObject(candidate.nodeJson());var actual=freezeCall(run,node,ModelMessageSources.verifiedValues(node,candidate.verifiedInputsJson()),candidate.iterationId());
  if(!Objects.equals(RunJsonBoundary.canonicalFull(actual),candidate.imageSourcesJson()))throw error("逐次图片固定元信息已变化",409);
 }
 static JSONObject withCallSnapshot(JSONObject resources,String encoded){
  if(encoded==null)return resources;var snapshot=JSON.parseObject(encoded);RunJsonBoundary.fields(snapshot,Set.of("nodeId","reference","file"),Set.of("iterationId"));String ref=checked(snapshot.get("reference"));var fixed=snapshot.getJSONObject("file");if(fixed==null||!ref.equals(fixed.get("fileRef")))throw error("图片快照缺少准确文件元信息",409);
  var result=resources==null?new JSONObject():JSON.parseObject(resources.toJSONString(JSONWriter.Feature.WriteMapNullValue));var bindings=result.getJSONObject("attachmentFiles");if(bindings==null){bindings=new JSONObject();result.put("attachmentFiles",bindings);}String id=ref.substring("paiflow-file:".length());if(bindings.containsKey(id)&&!ToolSchema.same(bindings.get(id),fixed))throw error("逐次图片和Run冻结文件不一致",409);bindings.put(id,fixed);return result;
 }
 static String operationSnapshot(String approvalJson){if(approvalJson==null)return null;var approval=JSON.parseObject(approvalJson);var candidate=approval==null?null:approval.getJSONObject("candidate");return candidate==null?null:candidate.getString("imageSourcesJson");}
 /** 只解析固定SYSTEM_IMAGE的原字面量或根引用，不把任意URL/未完成上游当已上传文件。 */
 static String reference(JSONObject node,JSONObject input){var fields=node.getJSONObject("data").getJSONArray("inputs");if(fields==null)return null;var selected=new JSONArray();for(Object raw:fields)if("SYSTEM_IMAGE".equals(((JSONObject)raw).get("name")))selected.add(raw);if(selected.isEmpty())return null;if(selected.size()!=1)throw error("模型图片输入重复",409);var field=selected.getJSONObject(0);var binding=field.getJSONObject("schema").getJSONObject("value");if(binding!=null&&"ref".equals(binding.get("type"))){var ref=binding.getJSONObject("content");if(ref==null||!ref.getString("nodeId","").startsWith("node-start::"))throw error("模型图片动态来源须先有中心已完成对象证明",503);}
  var projection=JSONObject.of("id",node.get("id"),"data",JSONObject.of("inputs",selected));Object value=WorkflowInputSources.values(JSONObject.of("nodes",new JSONArray()),projection,input,new JSONArray()).get("SYSTEM_IMAGE");return value==null||"".equals(value)?null:checked(value);
 }
 public JSONObject freeze(RunRecord run,JSONObject graph,JSONObject input,JSONObject resources){var result=JSON.parseObject(resources.toJSONString(JSONWriter.Feature.WriteMapNullValue));var images=new JSONObject();var bindings=result.getJSONObject("attachmentFiles");if(bindings==null)bindings=new JSONObject();
  for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if(!imageNode(node)||dynamic(node))continue;String ref=reference(node,input);if(ref==null)continue;var fixed=identities.asUser(run.getOwnerUserId(),()->files().freezeForModel(run.getSpaceId(),run.getOwnerUserId(),run.getWorkflowVersionId(),ref));String id=ref.substring("paiflow-file:".length());if(bindings.containsKey(id)&&!ToolSchema.same(bindings.get(id),fixed))throw error("图片固定文件来源存在冲突",409);bindings.put(id,fixed);images.put(node.getString("id"),ref);}
  if(!images.isEmpty()){result.put("attachmentFiles",bindings);result.put("modelImageInputs",images);}return result;
 }
 static JSONArray expected(JSONObject node,Map<String,Object> values,JSONArray messages){if(!imageNode(node)||values.get("SYSTEM_IMAGE")==null||"".equals(values.get("SYSTEM_IMAGE")))return messages;String reference=checked(values.get("SYSTEM_IMAGE"));var result=JSON.parseArray(messages.toJSONString(JSONWriter.Feature.WriteMapNullValue));if(!result.isEmpty()&&"image".equals(result.getJSONObject(0).get("content_type"))){if(!reference.equals(result.getJSONObject(0).get("content")))throw error("历史图片与当前固定图片不一致",409);return result;}result.add(0,JSONObject.of("role","user","content",reference,"content_type","image"));return result;}
 static boolean hasImages(JSONObject parameters){var messages=parameters.getJSONArray("messages");return messages!=null&&messages.stream().anyMatch(raw->raw instanceof JSONObject message&&"image".equals(message.get("content_type")));}
 static long reservedBytes(JSONObject parameters,JSONObject resources){long total=0;if(!hasImages(parameters))return 0;var bindings=resources==null?null:resources.getJSONObject("attachmentFiles");for(Object raw:parameters.getJSONArray("messages")){var message=(JSONObject)raw;if(!"image".equals(message.get("content_type")))continue;String ref=checked(message.get("content"));var fixed=bindings==null?null:bindings.getJSONObject(ref.substring("paiflow-file:".length()));if(fixed==null||!(fixed.get("bytes") instanceof Number size)||size.longValue()<1||size.longValue()>25L*1024*1024)throw error("图片预算缺少固定实际字节来源",403);try{total=Math.addExact(total,Math.multiplyExact((size.longValue()+2)/3,4));}catch(ArithmeticException overflow){throw error("图片字节预算溢出",413);}}return total;}
 /** 完整原字节只进入私有Provider请求；先核当前Run/租约/节点/冻结文件及实际PNG/JPEG。 */
 public JSONObject privateParameters(ModelOperationPorts.PrivateGrant grant){var parameters=JSON.parseObject(grant.parametersJson());var messages=parameters.getJSONArray("messages");if(messages==null||messages.stream().noneMatch(raw->raw instanceof JSONObject m&&"image".equals(m.get("content_type"))))return parameters;
  var binding=grant.binding();var run=runs.find(binding.getString("runId"));if(run==null||!Objects.equals(run.getLeaseId(),binding.get("leaseId"))||!Objects.equals(run.getAttempt(),binding.get("attempt"))||!run.getWorkflowVersionId().toString().equals(binding.get("workflowVersionId")))throw error("图片私有出口的固定Run已变化",409);
  var task=JSON.parseObject(run.getAssignmentJson());var node=DataWorkerOperationService.find(task.getJSONObject("dsl"),binding.getString("nodeId"));var sources=task.getJSONObject("resourceSnapshots");
  var operation=operations==null?null:operations.find(grant.operationId());var approval=operation==null?null:JSON.parseObject(operation.getApprovalJson());var candidate=approval==null?null:approval.getJSONObject("candidate");String imageSnapshot=candidate==null?null:candidate.getString("imageSourcesJson");
  if(imageSnapshot!=null){
   if(!Objects.equals(operation.getRunId(),run.getId())||!Objects.equals(operation.getLeaseId(),run.getLeaseId())||!Objects.equals(operation.getAttempt(),run.getAttempt())||!Objects.equals(operation.getGrantId(),grant.grantId())||!Objects.equals(operation.getNodeId(),binding.get("nodeId"))||!Objects.equals(operation.getIterationId(),binding.get("iterationId"))||!Objects.equals(operation.getParametersJson(),grant.parametersJson())||!"RUNNING".equals(operation.getState())||node==null||!imageNode(node))throw error("逐次图片私有许可与真实操作不一致",403);
   var snapshot=JSON.parseObject(imageSnapshot);if(!Objects.equals(snapshot.get("nodeId"),node.get("id"))||!Objects.equals(snapshot.get("iterationId"),operation.getIterationId()))throw error("逐次图片节点作用域不一致",403);
   int count=0;for(Object raw:messages){var message=(JSONObject)raw;if(!"image".equals(message.get("content_type")))continue;if(++count>1||!Objects.equals(snapshot.get("reference"),checked(message.get("content"))))throw error("图片偏离逐次固定对象",403);String ref=checked(message.get("content"));var content=identities.asUser(run.getOwnerUserId(),()->files().readForModelCall(run,ref,snapshot.getJSONObject("file")));message.put("content",encodedImage(content.bytes()));}return parameters;
  }
  var refs=sources==null?null:sources.getJSONObject("modelImageInputs");if(node==null||!imageNode(node)||refs==null)throw error("图片消息没有固定模型及文件来源",403);
  int count=0;for(Object raw:messages){var message=(JSONObject)raw;if(!"image".equals(message.get("content_type")))continue;if(++count>1)throw error("原图片模型只接受一个当前图片",422);String ref=checked(message.get("content"));if(!ref.equals(refs.getString(binding.getString("nodeId"))))throw error("图片消息偏离固定节点对象",403);var content=identities.asUser(run.getOwnerUserId(),()->files().readForRun(run.getId(),ref));byte[] bytes=content.bytes();boolean png=bytes.length>=8&&bytes[0]==(byte)137&&bytes[1]==80&&bytes[2]==78&&bytes[3]==71&&bytes[4]==13&&bytes[5]==10&&bytes[6]==26&&bytes[7]==10;boolean jpg=bytes.length>=3&&bytes[0]==(byte)255&&bytes[1]==(byte)216&&bytes[2]==(byte)255;if(!png&&!jpg)throw error("模型图片字节不是PNG/JPEG",415);message.put("content",Base64.getEncoder().encodeToString(bytes));}
  return parameters;
 }
 private static String encodedImage(byte[] bytes){boolean png=bytes.length>=8&&bytes[0]==(byte)137&&bytes[1]==80&&bytes[2]==78&&bytes[3]==71&&bytes[4]==13&&bytes[5]==10&&bytes[6]==26&&bytes[7]==10;boolean jpg=bytes.length>=3&&bytes[0]==(byte)255&&bytes[1]==(byte)216&&bytes[2]==(byte)255;if(!png&&!jpg)throw error("模型图片字节不是PNG/JPEG",415);return Base64.getEncoder().encodeToString(bytes);}
}
