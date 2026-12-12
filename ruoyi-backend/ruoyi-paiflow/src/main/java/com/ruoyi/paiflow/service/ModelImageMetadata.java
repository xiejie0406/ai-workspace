package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.RunRecord;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原页投影复核已冻结图片来源；这些域不是可调用资源，也不能任意忽略。 */
public final class ModelImageMetadata {
 private ModelImageMetadata() {}
 public static Set<String> require(RunRecord run,JSONObject graph,JSONObject input,JSONObject resources) {
  var expected=new JSONObject();var ids=new HashSet<String>();
  for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if(!"spark-llm".equals(ModelNodeSemantics.type(node))||!ModelImageSources.imageNode(node)||ModelImageSources.dynamic(node))continue;String ref=ModelImageSources.reference(node,input);if(ref!=null){expected.put(node.getString("id"),ref);ids.add(ref.substring(13));}}
  if(resources==null||!resources.containsKey("attachmentFiles")&&!resources.containsKey("modelImageInputs")){if(run!=null&&!expected.isEmpty())throw error("模型图片缺少固定文件来源",409);return Set.of();}
  if(!(resources.get("attachmentFiles") instanceof JSONObject files)||files.isEmpty()
    ||!(resources.get("modelImageInputs") instanceof JSONObject images)||images.isEmpty())throw error("图片固定来源不完整",409);
  if(!ToolSchema.same(expected,images)||!ids.equals(files.keySet()))throw error("图片固定来源偏离节点输入",409);
  Set<String> required=Set.of("id","fileRef","authorizationContext","modelOwnerUserId","workflowVersionId","ownerUserId","spaceId","sha256","bytes","contentType","fileName","businessContext","resourceId");
  for(String id:ids){if(!(files.get(id) instanceof JSONObject file)||!file.keySet().containsAll(required)
    ||file.keySet().stream().anyMatch(key->!required.contains(key)&&!"chatId".equals(key)))throw error("图片固定文件元数据不完整",409);
   if(!id.equals(file.get("id"))||!("paiflow-file:"+id).equals(file.get("fileRef"))||!"MODEL_NODE".equals(file.get("authorizationContext"))
      ||!(file.get("sha256") instanceof String sha)||!sha.matches("[0-9a-f]{64}")
      ||!(file.get("bytes") instanceof Number bytes)||bytes.longValue()<1||bytes.longValue()>25L*1024*1024
      ||!Set.of("image/png","image/jpeg").contains(file.getString("contentType",""))
      ||!(file.get("fileName") instanceof String)||!(file.get("resourceId") instanceof String)&&!(file.get("resourceId") instanceof Number)
      ||!Set.of("CHAT","WORKFLOW","IMAGE").contains(file.getString("businessContext","")))throw error("图片固定文件元数据无效",409);
   for(String key:Set.of("modelOwnerUserId","ownerUserId","spaceId","workflowVersionId"))if(!(file.get(key) instanceof Number n)||n.longValue()<1||n.doubleValue()!=n.longValue())throw error("图片固定文件主体无效",409);
   if("CHAT".equals(file.get("businessContext"))&&!Objects.equals(file.getLong("modelOwnerUserId"),file.getLong("ownerUserId")))throw error("图片固定文件主体不一致",409);
   if("CHAT".equals(file.get("businessContext"))){if(!(file.get("chatId") instanceof Number chat)||chat.longValue()<1||chat.doubleValue()!=chat.longValue()||!Objects.equals(file.getLong("chatId"),file.getLong("resourceId")))throw error("图片固定会话来源无效",409);}
   else if(file.containsKey("chatId"))throw error("图片固定会话来源无效",409);
   if(run!=null&&(!Objects.equals(run.getOwnerUserId(),file.getLong("modelOwnerUserId"))||!Objects.equals(run.getSpaceId(),file.getLong("spaceId"))||!Objects.equals(run.getWorkflowVersionId(),file.getLong("workflowVersionId"))))throw error("图片固定文件偏离运行主体",409);
  }
  return Set.of("attachmentFiles","modelImageInputs");
 }
}
