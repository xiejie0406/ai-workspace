package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowScopeFacade;
import com.ruoyi.paiflow.domain.WorkflowRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** 原工作流发布衍生接口从正式固定版本/渠道与当前准备读取事实，不能手动写成功。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowPublicationService {
    private final WorkflowService workflows;private final LegacyWorkflowScopeFacade legacy;private final WorkflowMapper versions;private final WorkflowPublicationMapper mapper;private final PublicationPreparationMapper preparations;
    private final PublicationManagementService publication;private final ResourceAccessService access;private final AgentService agents;
    public WorkflowPublicationService(WorkflowService workflows,LegacyWorkflowScopeFacade legacy,WorkflowMapper versions,WorkflowPublicationMapper mapper,PublicationPreparationMapper preparations,PublicationManagementService publication,ResourceAccessService access,AgentService agents){this.workflows=workflows;this.legacy=legacy;this.versions=versions;this.mapper=mapper;this.preparations=preparations;this.publication=publication;this.access=access;this.agents=agents;}
    public boolean canPublish(long id,String header){legacy.detail(id,header,null);return publication.canPublishWorkflow(id,header);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public boolean invalidate(long id,String header) {
        legacy.detail(id,header,null);var before=workflows.require(id,null,"paiflow:workflow:edit",3,false);long owner=access.requirePermission("paiflow:publication:edit");access.requireSpace(before.getSpaceId(),"paiflow:publication:edit",3,true);
        var flow=workflows.require(id,before.getSpaceId(),"paiflow:workflow:edit",3,true);
        if(preparations.count(flow.getSpaceId(),owner)>1000)throw new ServiceException("发布准备超出核对预算",413);
        for(var prepared:preparations.list(flow.getSpaceId(),owner,0,1000))if(Objects.equals(prepared.getWorkflowId(),id) && Objects.equals(prepared.getSpaceId(),flow.getSpaceId()) && Objects.equals(prepared.getOwnerUserId(),owner) && "PENDING".equals(prepared.getState()))mapper.invalidate(owner,id,flow.getSpaceId(),prepared.getId(),flow.getRevision());
        access.requireSpace(flow.getSpaceId(),"paiflow:publication:edit",3,false);if(access.requirePermission("paiflow:publication:edit")!=owner)throw new ServiceException("发布主体已变化",403);return true;
    }
    private WorkflowRecord source(String flowId,String header){var row=versions.findByFlowId(flowId);if(row==null)throw new ServiceException("工作流不存在",404);legacy.detail(row.getId(),header,null);return workflows.require(row.getId(),row.getSpaceId(),"paiflow:workflow:query",3,false);}
    private List<Map<String,Object>> published(WorkflowRecord row){var values=mapper.published(row.getId(),row.getSpaceId());if(values.size()>1000)throw new ServiceException("发布记录超过读取预算",413);return values;}
    public List<JSONObject> results(String flowId,String name,String header) {
        var row=source(flowId,header);if(name==null || name.isBlank() || name.length()>128)throw new ServiceException("版本名称无效",400);var fixed=versions.versionByName(row.getId(),name);if(fixed==null)return List.of();
        var seen=new HashSet<Long>();var result=new ArrayList<JSONObject>();for(var value:published(row))if(number(value,"versionId")==fixed.getId() && seen.add(number(value,"publishChannel")))result.add(JSONObject.of("publishChannel",number(value,"publishChannel"),"publishResult","成功","workflowVersionId",fixed.getId()));return result;
    }
    public JSONObject maximum(String flowId,String header) {
        var row=source(flowId,header);var values=published(row);if(values.isEmpty())return null;long id=number(values.get(0),"versionId");var fixed=workflows.versionDetail(id);String data=fixed.getString("data");
        return JSONObject.of("version",values.get(0).get("name"),"versionNum",values.get(0).get("versionNum"),"workflowVersionId",id,"data",data,"ioInversion",io(JSON.parseObject(data)));
    }
    public JSONObject maximumByBot(long bot,String header) {
        agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);Long workflow=agent.getLong("workflowId");if(workflow==null)return JSONObject.of("workflowMaxVersion","Draft Version","versionNum","0");
        var row=workflows.require(workflow,agent.getLong("spaceId"),"paiflow:workflow:query",3,false);var values=published(row);return values.isEmpty()?JSONObject.of("workflowMaxVersion","Draft Version","versionNum","0"):JSONObject.of("workflowMaxVersion",values.get(0).get("name"),"versionNum",values.get(0).get("versionNum"));
    }
    public static JSONObject io(JSONObject canvas) {
        JSONObject start=null,end=null;var nodes=canvas==null?null:canvas.getJSONArray("nodes");if(nodes==null)throw new ServiceException("正式版本画布缺少节点",409);
        for(Object raw:nodes)if(raw instanceof JSONObject node){String id=node.getString("id");if(id!=null && id.startsWith("node-start::"))start=node.getJSONObject("data");if(id!=null && id.startsWith("node-end::"))end=node.getJSONObject("data");}
        if(start==null || end==null)throw new ServiceException("正式版本画布缺少开始或结束",409);var inputs=new JSONArray();var outputs=new JSONArray();
        var startOutputs=start.getJSONArray("outputs");if(startOutputs!=null)for(Object raw:startOutputs){var field=(JSONObject)raw;var schema=field.getJSONObject("schema");inputs.add(JSONObject.of("id",UUID.randomUUID().toString(),"name",field.get("name"),"required",field.get("required"),"schema",JSONObject.of("type",schema.get("type"),"value",JSONObject.of("type","ref","content",JSONObject.of("id",UUID.randomUUID().toString(),"name","")))));}
        var parameters=end.get("nodeParam") instanceof String text?JSON.parseObject(text):end.getJSONObject("nodeParam");int mode=parameters==null?0:parameters.getIntValue("outputMode",0);
        if(mode==1){for(String name:List.of("content","reasoning_content"))outputs.add(JSONObject.of("id",UUID.randomUUID().toString(),"name",name,"schema",JSONObject.of("type","string")));}
        else if(mode==0){var endInputs=end.getJSONArray("inputs");if(endInputs!=null)for(Object raw:endInputs){var field=(JSONObject)raw;outputs.add(JSONObject.of("id",UUID.randomUUID().toString(),"name",field.get("name"),"schema",JSONObject.of("type",field.getJSONObject("schema").get("type"))));}}
        else throw new ServiceException("正式版本结束节点输出模式无效",409);
        return JSONObject.of("inputs",inputs,"outputs",outputs);
    }
    private static long number(Map<String,Object> value,String key){return ((Number)value.get(key)).longValue();}
}
