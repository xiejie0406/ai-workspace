package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.NodeCatalog;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 保留原提示词工作流选择与Start参数分类算法，就绪状态复用真实发布预检。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowPromptQueryService {
 private final WorkflowMapper mapper;private final AgentMapper agents;private final WorkflowService workflows;
 private final DefaultPersonalSpaceService defaults;private final ResourceAccessService access;private final PublicationManagementService publication;
 public WorkflowPromptQueryService(WorkflowMapper mapper,AgentMapper agents,WorkflowService workflows,DefaultPersonalSpaceService defaults,ResourceAccessService access,PublicationManagementService publication){this.mapper=mapper;this.agents=agents;this.workflows=workflows;this.defaults=defaults;this.access=access;this.publication=publication;}
 private Long space(String header){return defaults.existing(defaults.select(header,null,"paiflow:workflow:query"),"paiflow:workflow:query");}
 public List<JSONObject> list(String header,String search){if(search!=null&&search.length()>200)throw error("工作流检索词过长",400);Long space=space(header);if(space==null)return List.of();var rows=mapper.list(space,search,null,2,0,10001);if(rows.size()>10000)throw error("提示词工作流目录超过读取预算",413);var result=new ArrayList<JSONObject>();for(var row:rows){workflows.require(row.getId(),space,"paiflow:workflow:query",3,false);var agent=agents.byWorkflow(row.getId());if(agent==null||agent.getDeleted()!=0||!Objects.equals(agent.getSpaceId(),space))continue;access.requireSpace(space,"paiflow:agent:query",3,false);var view=flags(row.getCanvasJson());view.put("id",agent.getId());view.put("workflowId",row.getId());view.put("name",agent.getName());view.put("flowId",row.getFlowId());view.put("description",row.getDescription());view.put("isCanPublish",publication.canPublishWorkflow(row.getId(),header));result.add(view);}access.requireSpace(space,"paiflow:workflow:query",3,false);return result;}
 public JSONObject status(String header,long id){Long space=space(header);if(space==null)throw error("工作流不存在或不可访问",404);var row=workflows.require(id,space,"paiflow:workflow:query",3,false);var result=flags(row.getCanvasJson());result.put("isDeleted",false);result.put("isCanPublish",publication.canPublishWorkflow(id,header));return result;}
 static JSONObject flags(String canvas){
  var result=JSONObject.of("isLLm",false,"isMultiParams",false);if(canvas==null||canvas.isBlank())return result;
  JSONObject graph;try{graph=JSON.parseObject(canvas);}catch(RuntimeException invalid){throw error("原工作流画布格式无效",409);}if(graph==null||!(graph.get("nodes") instanceof JSONArray nodes))throw error("原工作流画布缺少节点",409);
  JSONObject start=null;for(Object raw:nodes){if(!(raw instanceof JSONObject node))throw error("原工作流节点格式无效",409);String type=NodeCatalog.typeOf(node.getString("id"));if("spark-llm".equals(type))result.put("isLLm",true);if("node-start".equals(type)){if(start!=null)throw error("原工作流有多个开始节点",409);start=node;}}
  if(start==null)return result;var data=start.getJSONObject("data");var outputs=data==null?null:data.getJSONArray("outputs");if(outputs==null)return result;
  boolean multi=outputs.size()>2;if(outputs.size()==2){int files=0,texts=0;for(Object raw:outputs){if(!(raw instanceof JSONObject output))throw error("原开始参数格式无效",409);var schema=output.getJSONObject("schema");String type=schema==null?null:schema.getString("type");if(type!=null&&type.startsWith("array")){multi=true;break;}if("file".equals(output.getString("fileType")))files++;else texts++;}multi=multi||files>1||texts>1;}result.put("isMultiParams",multi);return result;
 }
}
