package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.ApiKeyMapper;
import com.ruoyi.paiflow.mapper.PublicationPreparationMapper;
import com.ruoyi.paiflow.mapper.WorkflowMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 原发布管理页面的读取/分发；发布状态只来自中心实际渠道登记，不复制原空成功。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PublicationManagementService {
    private org.springframework.beans.factory.ObjectProvider<ConversationStatisticsService> statistics;
    @org.springframework.beans.factory.annotation.Autowired public void useStatistics(org.springframework.beans.factory.ObjectProvider<ConversationStatisticsService> provider){statistics=provider;}
    private static final Set<String> CHANNELS=Set.of("MARKET","API","MCP","WECHAT","FEISHU");
    private final AgentService agents;private final ApplicationService applications;private final ApiKeyService api;
    private final CatalogService catalog;private final AgentTemplateCatalog categories;private final ApiKeyMapper apiMapper;
    private final PublicationPreparationService preparations;private final PublicationPreparationMapper preparationMapper;
    private final WorkflowMapper versions;private final WorkflowService workflows;private final ResourceAccessService access;
    private WechatCallbackService wechat;
    private com.ruoyi.paiflow.mapper.ApplicationMapper applicationRecords;private PublicationReadinessService readiness;
    private org.mybatis.spring.SqlSessionTemplate session;
    @org.springframework.beans.factory.annotation.Autowired public void useSession(org.mybatis.spring.SqlSessionTemplate session){this.session=session;}
    @org.springframework.beans.factory.annotation.Autowired public void useReadiness(com.ruoyi.paiflow.mapper.ApplicationMapper records,PublicationReadinessService readiness){this.applicationRecords=records;this.readiness=readiness;}
    @org.springframework.beans.factory.annotation.Autowired public void useWechat(WechatCallbackService wechat){this.wechat=wechat;}
    public PublicationManagementService(AgentService agents,ApplicationService applications,ApiKeyService api,CatalogService catalog,
            AgentTemplateCatalog categories,ApiKeyMapper apiMapper,PublicationPreparationService preparations,
            PublicationPreparationMapper preparationMapper,WorkflowMapper versions,WorkflowService workflows,ResourceAccessService access){
        this.agents=agents;this.applications=applications;this.api=api;this.catalog=catalog;this.categories=categories;this.apiMapper=apiMapper;
        this.preparations=preparations;this.preparationMapper=preparationMapper;this.versions=versions;this.workflows=workflows;this.access=access;
    }
    private JSONObject source(long bot,String header){agents.legacyDetail(bot,header);return agents.detail(bot,null);}
    private List<JSONObject> apps(long bot,String header){return applications.legacyList(header).stream().filter(app->Objects.equals(app.getLong("botId"),bot)).toList();}
    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public JSONObject detail(long bot,String header){
        var agent=source(bot,header);var channels=new ArrayList<String>();long space=agent.getLongValue("spaceId");access.requireSpace(space,"paiflow:publication:query",3,false);
        if(!catalog.publicationsForAgent(bot,space).isEmpty())channels.add("MARKET");
        var owned=apps(bot,header);for(var app:owned){var p=apiMapper.publication(app.getString("id"));if("READY".equals(app.getString("state")) && p!=null && sameNumber(p.get("workflowVersionId"),app.getLong("workflowVersionId")) && sameNumber(p.get("applicationRevision"),app.getLong("revision"))){channels.add("API");break;}}
        var bindings=wechat==null?List.<JSONObject>of():wechat.bindings(bot,header);var authorized=bindings.stream().filter(row->"AUTHORIZED".equals(row.getString("authorizationState"))).toList();
        return JSONObject.of("botId",bot,"botName",agent.get("botName"),"botDesc",agent.get("botDesc"),"version",agent.get("version"),
            "publishStatus",channels.isEmpty()?0:1,"publishChannels",channels,"wechatRelease",0,"wechatAppid",authorized.size()==1?authorized.get(0).get("authorizerAppId"):null,"wechatAuthorizationState",authorized.isEmpty()?"NOT_BOUND":"AUTHORIZED","wechatBindings",bindings,
            "maasId",owned.size()==1?owned.get(0).get("id"):null,"createTime",agent.get("createTime"),"updateTime",agent.get("updateTime"),
            "uid",agent.get("uid"),"spaceId",agents.legacyDetail(bot,header).get("spaceId"),
            "channelStates",JSONObject.of("MARKET",channels.contains("MARKET")?"LISTED":"INACTIVE","API",channels.contains("API")?"ACTIVE":"INACTIVE","MCP","not_implemented_upstream","WECHAT",authorized.isEmpty()?"NOT_BOUND":"AUTHORIZED_REQUIRES_MESSAGE_CHANNEL","FEISHU","not_implemented_upstream"));
    }
    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public JSONObject prepare(long bot,String header,String channel){
        if(!CHANNELS.contains(channel))throw new ServiceException("发布渠道无效",400);var agent=source(bot,header);
        if(!Set.of("API","MARKET").contains(channel))return JSONObject.of("success",false,"errorMessage",unavailable(channel),"data",JSONObject.of("publishType",channel,"success",false,"errorMessage",unavailable(channel),"preparationId",null,"preparations",List.of()));
        long owner=access.requirePermission("paiflow:publication:query"),space=agent.getLongValue("spaceId");access.requireSpace(space,"paiflow:publication:query",3,false);
        if(preparationMapper.count(space,owner)>1000)throw new ServiceException("发布准备超出单次读取预算",413);
        var owned=apps(bot,header);var choices=new ArrayList<JSONObject>();
        for(var p:preparationMapper.list(space,owner,0,1000))if(Objects.equals(p.getAgentId(),bot) && channel.equals(p.getChannel()) && "PENDING".equals(p.getState())){
            var app=owned.stream().filter(item->Objects.equals(item.getString("id"),p.getApplicationId()) && "READY".equals(item.getString("state")) && Objects.equals(item.getLong("revision"),p.getApplicationRevision()) && Objects.equals(item.getLong("workflowVersionId"),p.getWorkflowVersionId())).findFirst().orElse(null);
            if(app!=null)choices.add(JSONObject.of("id",p.getId(),"applicationId",p.getApplicationId(),"workflowVersionId",p.getWorkflowVersionId(),"applicationRevision",p.getApplicationRevision()));
        }
        boolean unique=choices.size()==1;String error=unique?null:choices.isEmpty()?"请先为固定应用版本完成调试并建立该渠道发布准备":"存在多个固定版本准备，请明确选择，不自动发布最新版本";
        var data=JSONObject.of("publishType",channel,"success",unique,"errorMessage",error,"preparationId",unique?choices.get(0).get("id"):null,"preparations",choices);
        if("API".equals(channel)){
            data.put("apiEndpoint",unique?"/paiflow/public/applications/"+choices.get(0).getString("applicationId")+"/invoke":null);data.put("documentation",null);data.put("apiKey",null);data.put("authType","X-PaiFlow-API-Key");data.put("credentialDisclosure","create_once");data.put("suggestedConfig",JSONObject.of("rateLimitPerMinute",100,"enableAuth",true));
        }else{
            var fixed=unique?versions.version(choices.get(0).getLongValue("workflowVersionId")):null;
            data.put("workflowConfigJson",fixed==null?null:fixed.getCanvasJson());data.put("botMultiFileParam",multiFile(agent));data.put("botName",agent.get("botName"));data.put("botDescription",agent.get("botDesc"));data.put("botAvatar",agent.get("avatar"));data.put("suggestedTags",List.of());data.put("categoryOptions",categories.types("zh").stream().map(type->type.getString("typeName")).toList());
        }
        access.requireSpace(space,"paiflow:publication:query",3,false);return JSONObject.of("success",unique,"errorMessage",error,"data",data);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject execute(long bot,String header,JSONObject request){
        var agent=source(bot,header);if(request==null || !Set.of("publishType","action","publishData").containsAll(request.keySet()))throw new ServiceException("发布请求字段无效",400);
        String channel=request.getString("publishType"),action=request.getString("action");if(!CHANNELS.contains(channel==null?"":channel) || !Set.of("PUBLISH","OFFLINE").contains(action==null?"":action))throw new ServiceException("发布渠道或动作无效",400);
        if(!Set.of("API","MARKET").contains(channel))throw new ServiceException(unavailable(channel),503);
        var data=request.getJSONObject("publishData");if(data==null)data=new JSONObject();
        if("OFFLINE".equals(action)){
            if("API".equals(channel)){for(var app:apps(bot,header))if(apiMapper.publication(app.getString("id"))!=null)api.unpublish(app.getString("id"));}
            else for(var row:catalog.publicationsForAgent(bot,agent.getLongValue("spaceId")))catalog.withdraw(row.getId(),row.getRevision());
            return JSONObject.of("channel",channel,"state","INACTIVE","publishStatus",0);
        }
        String id=data.getString("preparationId");if(id==null || !id.matches("[0-9a-f-]{36}"))throw new ServiceException("发布必须携带先前明确选择的固定版本preparationId",409);
        var prepared=preparations.detail(id);if(!Objects.equals(prepared.getLong("agentId"),bot) || !Objects.equals(prepared.getLong("spaceId"),agent.getLong("spaceId")) || !channel.equals(prepared.getString("channel")))throw new ServiceException("发布准备不属于当前智能体或渠道",409);
        if("API".equals(channel)){
            if(Boolean.FALSE.equals(data.getBoolean("enableAuth")))throw new ServiceException("应用API不允许关闭密钥认证",422);
            if(data.get("authType")!=null && !"X-PaiFlow-API-Key".equals(data.getString("authType")))throw new ServiceException("本渠道使用X-PaiFlow-API-Key认证",422);
            if(data.get("allowedOrigins") instanceof JSONArray origins && !origins.isEmpty())throw new ServiceException("该API跨域配置尚未迁接；不能忽略请求并宣称生效",503);
            return api.publish(id,data.getIntValue("rateLimitPerMinute",100));
        }
        Integer category=category(data.getString("category"));var tags=data.getJSONArray("tags");List<String> labels=tags==null?List.of():tags.toJavaList(String.class);
        return catalog.listPrepared(id,data.getBooleanValue("allowCopy",false),category,labels,data.getString("visibility","PUBLIC"));
    }
    public WorkflowService.VersionPage versions(long bot,String header,int page,int size){var agent=source(bot,header);if(agent.getLong("workflowId")==null)throw new ServiceException("该智能体没有工作流版本",409);return workflows.versions(agent.getLongValue("workflowId"),agent.getLong("spaceId"),page,size);}
    /** 当前用户确有唯一可选准备且所有当前资源仍满足准入；不创建Run/许可或外呼。 */
    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public boolean canPublishWorkflow(long workflowId,String header) {
        var workflow=workflows.detail(workflowId,null);var binding=agents.bindingView(workflowId);if(binding==null)return false;
        var agent=source(binding.getLongValue("botId"),header);long space=workflow.getLongValue("spaceId");if(!Objects.equals(agent.getLong("spaceId"),space) || !Objects.equals(agent.getLong("workflowId"),workflowId))throw new ServiceException("工作流与智能体绑定不一致",409);
        long owner;try{owner=access.requirePermission("paiflow:publication:create");access.requireSpace(space,"paiflow:publication:create",3,false);}catch(ServiceException error){if(Integer.valueOf(403).equals(error.getCode()))return false;throw error;}
        if(applicationRecords==null || readiness==null)throw new ServiceException("当前发布就绪预检未装配",503);
        if(preparationMapper.count(space,owner)>1000)throw new ServiceException("发布准备超出单次读取预算",413);
        var eligible=new java.util.HashMap<String,List<com.ruoyi.paiflow.domain.PublicationPreparationRecord>>();
        for(var prepared:preparationMapper.list(space,owner,0,1000))if(Objects.equals(prepared.getWorkflowId(),workflowId) && Objects.equals(prepared.getAgentId(),agent.getLong("botId")) && "PENDING".equals(prepared.getState()) && Set.of("API","MARKET").contains(prepared.getChannel())) {
            var app=applicationRecords.find(prepared.getApplicationId());
            if(app!=null && app.getDeleted()==0 && "READY".equals(app.getState()) && Objects.equals(app.getSpaceId(),space) && Objects.equals(app.getOwnerUserId(),owner) && Objects.equals(app.getRevision(),prepared.getApplicationRevision()) && Objects.equals(app.getWorkflowVersionId(),prepared.getWorkflowVersionId()))eligible.computeIfAbsent(prepared.getChannel(),key->new ArrayList<>()).add(prepared);
        }
        for(var choices:eligible.values())if(choices.size()==1) {
            var prepared=choices.get(0);var app=applicationRecords.find(prepared.getApplicationId());
            if(app==null || app.getDeleted()!=0 || !"READY".equals(app.getState()) || !Objects.equals(app.getSpaceId(),space) || !Objects.equals(app.getOwnerUserId(),owner) || !Objects.equals(app.getRevision(),prepared.getApplicationRevision()) || !Objects.equals(app.getWorkflowVersionId(),prepared.getWorkflowVersionId()))continue;
            try{readiness.verify(prepared,app);if(session!=null)session.clearCache();var after=applicationRecords.find(app.getId());
                if(after==null || after.getDeleted()!=0 || !"READY".equals(after.getState()) || !Objects.equals(after.getSpaceId(),space) || !Objects.equals(after.getOwnerUserId(),owner) || !Objects.equals(after.getRevision(),prepared.getApplicationRevision()) || !Objects.equals(after.getWorkflowVersionId(),prepared.getWorkflowVersionId()))continue;
                access.requireSpace(space,"paiflow:publication:create",3,false);if(access.requirePermission("paiflow:publication:create")==owner)return true;
            }catch(ServiceException error){Integer code=error.getCode();if(code==null || code>=500 && code!=503)throw error;}
        }
        return false;
    }
    public JSONObject statistics(long bot,String header,Integer days){var service=statistics==null?null:statistics.getIfAvailable();if(service==null)throw new ServiceException("正式会话统计服务尚未装配",503);return service.read(bot,header,days);}
    private Integer category(String value){if(value==null || value.isBlank())return null;for(var type:categories.types("zh"))if(value.equals(type.getString("typeName")) || value.equals(type.getString("typeKey")))return type.getInteger("typeKey");throw new ServiceException("广场分类不存在",400);}
    static boolean multiFile(JSONObject agent){var raw=agent.get("extraInputsConfig");var fields=raw instanceof String text?JSON.parseArray(text):raw instanceof JSONArray array?array:null;if(fields==null)return false;return fields.stream().anyMatch(value->value instanceof JSONObject field && field.getString("type")!=null && Set.of("string","integer","number","boolean","array-string","array-integer","array-number","array-boolean","object","array-object").contains(field.getString("type")));}
    private static boolean sameNumber(Object left,Long right){return left instanceof Number n && right!=null && n.longValue()==right;}
    private static String unavailable(String channel){return "WECHAT".equals(channel)?"微信渠道需受控第三方平台配置、预授权及真实回调确认，当前不能标为已发布":channel+"原发布策略未提供完整实现，当前不能返回空成功";}
}
