package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原画布输入、简单IO、模型节点与问答标记读取；不将展示分类当运行/训练已成功。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowInspectionService {
 private final WorkflowService workflows;private final AgentService agents;private final DefaultPersonalSpaceService defaults;private final WorkflowPublicationService publications;
 public WorkflowInspectionService(WorkflowService workflows,AgentService agents,DefaultPersonalSpaceService defaults,WorkflowPublicationService publications){this.workflows=workflows;this.agents=agents;this.defaults=defaults;this.publications=publications;}
 private long space(String header){Long space=defaults.existing(defaults.select(header,null,"paiflow:workflow:query"),"paiflow:workflow:query");if(space==null)throw error("当前空间工作流不存在",404);return space;}
 private JSONObject graph(long id,String header){return graph(workflows.require(id,space(header),"paiflow:workflow:query",3,false));}
 private JSONObject flow(String flow,String header){return graph(workflows.requireFlow(flow,space(header),"paiflow:workflow:query",3,false));}
 private static JSONObject graph(WorkflowRecord row){if(row.getCanvasJson()==null||row.getCanvasJson().isBlank())throw error("工作流画布为空",409);var graph=JSON.parseObject(row.getCanvasJson());if(graph==null||!(graph.get("nodes") instanceof JSONArray))throw error("工作流画布缺少节点",409);return graph;}
 static JSONObject endpoint(JSONObject graph,String type){JSONObject found=null;for(Object raw:graph.getJSONArray("nodes"))if(raw instanceof JSONObject node&&type.equals(NodeCatalog.typeOf(node.getString("id")))){if(found!=null)throw error("工作流有重复开始或结束节点",409);found=node;}if(found==null||!(found.get("data") instanceof JSONObject data))throw error("工作流缺少开始或结束节点配置",409);return data;}
 public boolean simple(long id,String header){return simpleGraph(graph(id,header));}
 static boolean simpleGraph(JSONObject graph){return simpleFields(endpoint(graph,"node-start").getJSONArray("outputs"))&&simpleFields(endpoint(graph,"node-end").getJSONArray("inputs"));}
 private static boolean simpleFields(JSONArray fields){if(fields==null)throw error("工作流输入输出字段缺失",409);for(Object raw:fields){var field=(JSONObject)raw;var schema=field.getJSONObject("schema");String type=schema==null?null:schema.getString("type");if(type==null)throw error("工作流字段类型缺失",409);if(type.equals("object")||type.startsWith("array"))return false;}return true;}
 public String inputs(String flow,String header){var fields=endpoint(flow(flow,header),"node-start").getJSONArray("outputs");if(fields==null)throw error("开始节点输入字段缺失",409);return fields.toJSONString(JSONWriter.Feature.WriteMapNullValue);}
 public JSONObject types(String flow,String header){return WorkflowInputTemplateConverter.flowInputTypeConvert(inputs(flow,header));}
 public List<JSONObject> trainable(long id,String header){return trainableGraph(graph(id,header));}
 static List<JSONObject> trainableGraph(JSONObject graph){var models=new ArrayList<JSONObject>();var decisions=new ArrayList<JSONObject>();for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;String type=NodeCatalog.typeOf(node.getString("id"));if(!Set.of("spark-llm","decision-making").contains(type))continue;var data=node.getJSONObject("data");if(data==null)throw error("模型节点配置缺失",409);var parameters=data.getJSONObject("nodeParam");var value=JSONObject.of("nodeId",node.get("id"),"nodeName",data.get("label"),"domain",parameters==null?null:parameters.get("domain"));if(type.equals("spark-llm"))models.add(value);else decisions.add(value);}models.addAll(decisions);return models;}
 public boolean hasQuestion(long bot,String header){agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);Long workflow=agent.getLong("workflowId");if(workflow==null)throw error("智能体没有工作流",409);var graph=graph(workflows.require(workflow,space(header),"paiflow:workflow:query",3,false));return graph.getJSONArray("nodes").stream().anyMatch(raw->raw instanceof JSONObject node&&"question-answer".equals(NodeCatalog.typeOf(node.getString("id"))));}
 public JSONObject advanced(long bot,String header){agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);Long workflow=agent.getLong("workflowId");if(workflow==null)throw error("智能体没有工作流",409);var row=workflows.require(workflow,space(header),"paiflow:workflow:query",3,false);var config=row.getAdvancedConfigJson()==null?null:JSON.parseObject(row.getAdvancedConfigJson());return config==null?null:config.getJSONObject("chatBackground");}
 public List<JSONObject> models(String header,JSONObject body){if(body==null||body.get("flowId")==null||!(body.get("type") instanceof Integer kind)||(kind!=0&&kind!=1))throw error("工作流模型查询参数无效",400);JSONObject graph=flow(body.getString("flowId"),header);if(kind==1){var fixed=publications.maximum(body.getString("flowId"),header);if(fixed==null)throw error("工作流没有已发布固定版本",409);graph=JSON.parseObject(fixed.getString("data"));}var result=new ArrayList<JSONObject>();for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if(!"spark-llm".equals(NodeCatalog.typeOf(node.getString("id"))))continue;var data=node.getJSONObject("data");var parameters=data==null?null:data.getJSONObject("nodeParam");result.add(JSONObject.of("nodeId",node.get("id"),"nodeName",parameters==null?null:parameters.get("domain")));}return result;}
}
