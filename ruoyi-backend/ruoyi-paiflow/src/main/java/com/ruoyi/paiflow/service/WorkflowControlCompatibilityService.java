package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;import com.ruoyi.paiflow.domain.*;import com.ruoyi.paiflow.mapper.WorkflowMapper;
import java.util.*;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原复制和Talk配置经唯一工作流业务链处理；旧Provider App全局替换不能改写固定版本。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowControlCompatibilityService {
 private final WorkflowService workflows;private final AgentService agents;private final DefaultPersonalSpaceService defaults;private final WorkflowMapper mapper;private final WorkflowPublicationService publications;
 public WorkflowControlCompatibilityService(WorkflowService workflows,AgentService agents,DefaultPersonalSpaceService defaults,WorkflowMapper mapper,WorkflowPublicationService publications){this.workflows=workflows;this.agents=agents;this.defaults=defaults;this.mapper=mapper;this.publications=publications;}
 private long space(String header,String permission){Long value=defaults.existing(defaults.select(header,null,permission),permission);if(value==null)throw error("当前工作流空间不存在",404);return value;}
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public boolean copy(String header,String sourceFlow,String targetFlow,Long sourceRevision,Long targetRevision){
  long space=space(header,"paiflow:workflow:edit");var source=workflows.requireFlow(sourceFlow,space,"paiflow:workflow:query",3,false);var target=workflows.requireFlow(targetFlow,space,"paiflow:workflow:edit",3,false);if(source.getId().equals(target.getId()))throw error("源与目标工作流不能相同",400);
  // 同空间多个流程按稳定ID顺序锁定，禁止相向覆盖形成反序锁。
  for(var row:source.getId()<target.getId()?List.of(source,target):List.of(target,source))workflows.require(row.getId(),space,row.getId().equals(source.getId())?"paiflow:workflow:query":"paiflow:workflow:edit",3,true);
  source=workflows.require(source.getId(),space,"paiflow:workflow:query",3,false);target=workflows.require(target.getId(),space,"paiflow:workflow:edit",3,false);revision(source,sourceRevision);revision(target,targetRevision);JSONObject canvas=JSON.parseObject(source.getCanvasJson());PublicCanvasCopy.normalize(canvas,target.getFlowId());workflows.save(target.getId(),space,targetRevision,JSONObject.of("data",canvas));return true;
 }
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public JSONObject internalClone(String header,JSONObject request){
  RunJsonBoundary.fields(request,Set.of("maasId"),Set.of("botId","password","flowType","flowConfig"));long source=AgentKnowledgeBindingService.id(request.get("maasId"));long space=space(header,"paiflow:workflow:create");workflows.require(source,space,"paiflow:workflow:query",3,false);
  // 原password=xfyun不是认证；当前平台身份/资源权限始终由正常业务服务核验。
  if(request.get("botId")!=null)throw error("原外部Bot重绑定须先建立显式平台Agent映射，不能以客户端botId覆盖绑定",503);if(request.get("flowType")!=null&&!Objects.equals(request.getInteger("flowType"),3))throw error("原Talk子类型克隆须先完成对应Agent类型适配，不能冒充普通工作流",503);
  JSONObject config=request.getJSONObject("flowConfig");if(config!=null)talkFields(config);var cloned=workflows.legacyClone(source,space);long id=cloned.getLongValue("id");var row=workflows.require(id,space,"paiflow:workflow:edit",3,false);var copied=JSON.parseObject(row.getCanvasJson());PublicCanvasCopy.normalize(copied,row.getFlowId());var body=JSONObject.of("data",copied);if(config!=null)body.put("flowConfig",config);return workflows.save(id,space,row.getRevision(),body);
 }
 public JSONObject talk(String header,long bot,String version,String type){
  agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);Long workflow=agent.getLong("workflowId");if(workflow==null)throw error("智能体没有工作流配置",409);var row=workflows.require(workflow,space(header,"paiflow:workflow:query"),"paiflow:workflow:query",3,false);String raw=row.getFlowConfigJson();
  if(version!=null&&!version.isBlank()){if(version.length()>128)throw error("版本名称无效",400);var fixed=mapper.versionByName(workflow,version);if(fixed==null)throw error("工作流版本不存在",404);raw=workflows.versionDetail(fixed.getId()).getString("flowConfig");}
  else if("chat".equals(type)){var maximum=publications.maximum(row.getFlowId(),header);if(maximum!=null)raw=workflows.versionDetail(maximum.getLongValue("workflowVersionId")).getString("flowConfig");}
  if(raw==null||raw.isBlank())throw error("此工作流没有已保存的Talk配置",404);JSONObject config=JSON.parseObject(raw);if(config==null||config.isEmpty())throw error("此工作流没有已保存的Talk配置",404);var result=talkFields(config);result.put("botId",bot);result.put("flowId",row.getFlowId());workflows.require(workflow,row.getSpaceId(),"paiflow:workflow:query",3,false);return result;
 }
 public void replaceApplication(String header,String flow,String app){long space=space(header,"paiflow:workflow:edit");workflows.requireFlow(flow,space,"paiflow:workflow:edit",3,false);if(app==null||app.isBlank()||app.length()>128)throw error("原应用标识无效",400);throw error("原Provider App全局替换已由中心固定应用绑定替代；此接口不能改写已发布版本或授予供应商身份",503);}
 static JSONObject talkFields(JSONObject config){RunJsonBoundary.check(config,256*1024);var result=new JSONObject();for(String field:List.of("interactType","sceneId","sceneEnable","sceneMode","callSceneId","sceneCallConfig","vcn","vcnEnable"))if(config.containsKey(field))result.put(field,config.get(field));for(String field:List.of("interactType","sceneEnable","sceneMode","vcnEnable"))if(result.get(field)!=null){Object value=result.get(field);if(!(value instanceof Integer integer)||integer<0||integer>(field.equals("interactType")?2:1))throw error("Talk配置枚举无效",400);}for(String field:List.of("sceneId","callSceneId","vcn"))if(result.get(field)!=null&&(!(result.get(field) instanceof String text)||text.length()>255||text.codePoints().anyMatch(c->c<32||c==127)))throw error("Talk配置字段无效",400);if(result.get("sceneCallConfig")!=null)throw error("原sceneCallConfig可能含外部调用配置，须先完成专用字段/托管凭据适配",503);return result;}
 private static void revision(WorkflowRecord row,Long expected){if(expected==null||!expected.equals(row.getRevision()))throw error("源或目标工作流revision缺失或已变化",409);}
}
