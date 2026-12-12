package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import java.net.URI;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原运行反馈归属真实中心Run，状态/时间来自中心记录，不采信浏览器自报用量。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowFeedbackService {
    private final WorkflowFeedbackMapper feedback;private final RunMapper runs;private final WorkflowMapper workflows;private final AgentMapper agents;
    private final WorkflowService workflowService;private final DefaultPersonalSpaceService defaults;private final ResourceAccessService access;private final IdentityMappingService identities;
    private final Set<String> imageHosts;
    public WorkflowFeedbackService(WorkflowFeedbackMapper feedback,RunMapper runs,WorkflowMapper workflows,AgentMapper agents,WorkflowService workflowService,DefaultPersonalSpaceService defaults,ResourceAccessService access,IdentityMappingService identities,@Value("${paiflow.feedback.allowed-image-hosts:}")String hosts){this.feedback=feedback;this.runs=runs;this.workflows=workflows;this.agents=agents;this.workflowService=workflowService;this.defaults=defaults;this.access=access;this.identities=identities;this.imageHosts=new HashSet<>();for(String host:hosts.split(","))if(!host.isBlank())imageHosts.add(host.trim().toLowerCase(Locale.ROOT));}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void create(String header,JSONObject body){
        if(body==null)throw error("运行反馈不能为空",400);RunJsonBoundary.check(body,16384);long actor=access.requirePermission("paiflow:run:feedback");String sid=text(body.get("sid"),64,true);var run=runs.find(sid);
        if(run==null||!Objects.equals(run.getOwnerUserId(),actor))throw error("反馈运行不存在或不可访问",404);
        var selected=defaults.select(header,null,"paiflow:run:feedback");Long space=defaults.existing(selected,"paiflow:run:feedback");
        if(!Objects.equals(space,run.getSpaceId()))throw error("反馈运行不属于当前空间",404);access.requireSpace(space,"paiflow:run:feedback",3,true);
        var workflow=workflowService.require(run.getWorkflowId(),space,"paiflow:workflow:query",3,false);var agent=agents.byWorkflow(workflow.getId());
        if(agent==null||agent.getDeleted()!=0||!Objects.equals(agent.getSpaceId(),space))throw error("反馈工作流智能体已不可访问",404);
        if(!Objects.equals(workflow.getFlowId(),body.getString("flowId"))||body.get("botId")!=null&&RpaResourceService.positive(body.get("botId"))!=agent.getId())throw error("反馈运行、流程与智能体标识不一致",409);
        var row=new LinkedHashMap<String,Object>();row.put("sid",run.getId());row.put("workflowId",workflow.getId());row.put("flowId",workflow.getFlowId());row.put("agentId",agent.getId());row.put("spaceId",space);row.put("ownerUserId",actor);
        var login=identities.current();String nickname=login.getUser()==null?null:login.getUser().getNickName();row.put("userName",nickname==null?login.getUsername():nickname);
        row.put("description",text(body.get("description"),2000,true));row.put("picUrl",image(body.getString("picUrl")));row.put("status",run.getState());row.put("startTime",run.getExecutionStartedAt());
        var end=Set.of("COMPLETED","FAILED","CANCELLED").contains(run.getState())?run.getUpdateTime():null;row.put("endTime",end);
        row.put("costTime",end!=null&&run.getExecutionStartedAt()!=null&&!end.isBefore(run.getExecutionStartedAt())?Duration.between(run.getExecutionStartedAt(),end).toMillis():null);
        String code=null;if(run.getResultJson()!=null){try{var result=JSON.parseObject(run.getResultJson());if(result!=null&&result.get("error") instanceof JSONObject failure){String actual=failure.getString("code");if(actual!=null&&actual.length()<=128)code=actual;}}catch(RuntimeException ignored){/* 旧记录缺少可验证错误码，保留空值。 */}}row.put("errorCode",code);
        if(access.requirePermission("paiflow:run:feedback")!=actor)throw error("反馈提交主体已变化",403);access.requireSpace(space,"paiflow:run:feedback",3,false);
        if(feedback.insert(row)!=1)throw error("运行反馈保存失败",500);
    }
    public List<JSONObject> list(String header,String flowId){
        long actor=access.requirePermission("paiflow:run:query");var selected=defaults.select(header,null,"paiflow:run:query");Long space=defaults.existing(selected,"paiflow:run:query");
        var workflow=workflows.findByFlowId(text(flowId,64,true));if(space==null||workflow==null||!Objects.equals(workflow.getSpaceId(),space))throw error("反馈流程不存在或不可访问",404);
        workflowService.require(workflow.getId(),space,"paiflow:workflow:query",3,false);var rows=feedback.list(workflow.getId(),actor,space);if(rows.size()>1000)throw error("反馈列表超出读取预算",413);
        var result=new ArrayList<JSONObject>();for(var row:rows){var view=new JSONObject(row);view.remove("ownerUserId");view.put("uid",IdentityMappingService.legacyUid(actor));view.put("token",null);result.add(view);}
        if(access.requirePermission("paiflow:run:query")!=actor)throw error("反馈查询主体已变化",403);access.requireSpace(space,"paiflow:run:query",3,false);return result;
    }
    String image(String value){
        if(value==null||value.isBlank())return "";if(value.length()>2048||value.chars().anyMatch(Character::isISOControl)||value.contains("\\"))throw error("反馈图片地址无效",400);
        URI uri;try{uri=URI.create(value);}catch(RuntimeException e){throw error("反馈图片地址无效",400);}
        if(uri.getUserInfo()!=null||uri.getFragment()!=null)throw error("反馈图片地址无效",400);
        if(!uri.isAbsolute()&&value.startsWith("/profile/")&&!value.startsWith("//")&&uri.normalize().getPath().startsWith("/profile/")&&!value.contains("%"))return value;
        if(!"https".equals(uri.getScheme())||uri.getHost()==null||!imageHosts.contains(uri.getHost().toLowerCase(Locale.ROOT))||uri.getPort()!=-1&&uri.getPort()!=443)throw error("反馈图片须使用已批准的对象存储来源",400);return value;
    }
    private static String text(Object value,int max,boolean required){if(!(value instanceof String s)||s.length()>max||required&&s.isBlank())throw error("反馈字段为空或超过长度",400);return s;}
}
