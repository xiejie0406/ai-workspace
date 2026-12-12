package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.CatalogRecord;
import com.ruoyi.paiflow.mapper.AgentMapper;
import com.ruoyi.paiflow.mapper.ApplicationMapper;
import com.ruoyi.paiflow.mapper.CatalogMapper;
import com.ruoyi.paiflow.mapper.PublicationPreparationMapper;
import com.ruoyi.paiflow.mapper.WorkflowMapper;
import com.alibaba.fastjson2.JSON;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 原广场检索和收藏业务；仅展示经过显式确认的公开元数据，不借收藏授予源空间权限。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class CatalogService {
    private final CatalogMapper mapper;private final ResourceAccessService access;
    private final IdentityMappingService identities;private final AgentTemplateCatalog types;
    private final PublicationPreparationService preparationService;private final PublicationPreparationMapper preparations;
    private final ApplicationMapper apps;private final AgentMapper agents;
    private WorkflowMapper versions;private AgentService agentService;
    private PublicationReadinessService readiness;
    @org.springframework.beans.factory.annotation.Autowired
    public void useReadiness(PublicationReadinessService readiness){this.readiness=readiness;}
    @org.springframework.beans.factory.annotation.Autowired
    public void useCopyServices(WorkflowMapper versions,AgentService agents){this.versions=versions;this.agentService=agents;}
    public CatalogService(CatalogMapper mapper,ResourceAccessService access,IdentityMappingService identities,AgentTemplateCatalog types,
            PublicationPreparationService preparationService,PublicationPreparationMapper preparations,ApplicationMapper apps,AgentMapper agents){
        this.mapper=mapper;this.access=access;this.identities=identities;this.types=types;this.preparationService=preparationService;
        this.preparations=preparations;this.apps=apps;this.agents=agents;
    }
    public List<JSONObject> types(String language){access.requirePermission("paiflow:agent:query");return types.types(language);}
    public JSONObject page(Integer type,String search,int page,int size,boolean favorites) {
        long actor=access.requirePermission("paiflow:agent:query");
        if(page<1 || size<1 || size>50 || (long)(page-1)*size>Integer.MAX_VALUE)throw new ServiceException("广场分页参数无效",400);
        if(search!=null && search.length()>200)throw new ServiceException("搜索内容过长",400);
        var categories=categories(type);long count=mapper.count(actor,categories,search,favorites);
        var values=mapper.list(actor,categories,search,favorites,(long)(page-1)*size,size).stream().map(CatalogService::view).toList();
        if(access.requirePermission("paiflow:agent:query")!=actor)throw new ServiceException("当前主体已变化",403);
        return JSONObject.of("pageData",values,"totalCount",count,"pageSize",size,"page",page,"totalPages",(count+size-1)/size);
    }
    public JSONObject favorites(JSONObject body){
        if(body==null)throw new ServiceException("收藏查询不能为空",400);
        var page=page(body.getInteger("botType"),body.getString("searchValue"),body.getIntValue("pageIndex",1),Math.min(body.getIntValue("pageSize",15),50),true);
        var list=page.getJSONArray("pageData").toJavaList(JSONObject.class).stream().map(bot->JSONObject.of("bot",bot,"creator",bot.get("creatorName"),"addStatus",0)).toList();
        return JSONObject.of("total",page.get("totalCount"),"pageList",list);
    }
    public JSONObject detail(long id){return view(require(id,access.requirePermission("paiflow:agent:query")));}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void favorite(long id,boolean enabled){
        long actor=access.requirePermission("paiflow:agent:query");
        if(enabled){mapper.lock(id);require(id,actor);mapper.favorite(id,actor);require(id,actor);}
        else {if(id<1)throw new ServiceException("广场智能体ID无效",400);mapper.unfavorite(id,actor);}
        if(access.requirePermission("paiflow:agent:query")!=actor)throw new ServiceException("收藏主体已变化",403);
    }
    /** 用户提交MARKET准备后再明确公开；不对外宣称API/MCP/聊天已发布。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject listPrepared(String preparationId){return listPrepared(preparationId,false);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject listPrepared(String preparationId,boolean allowCopy){return listPrepared(preparationId,allowCopy,null,List.of(),"PUBLIC");}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject listPrepared(String preparationId,boolean allowCopy,Integer category,List<String> tags,String visibility){
        if(!List.of("PUBLIC","PRIVATE").contains(visibility==null?"":visibility) || tags==null || tags.size()>20 || tags.stream().anyMatch(tag->tag==null || tag.isBlank() || tag.length()>64))throw new ServiceException("广场可见性或标签无效",400);
        if(category!=null && types.types("zh").stream().noneMatch(type->Objects.equals(type.getInteger("typeKey"),category)))throw new ServiceException("广场分类不存在",400);
        var checked=preparationService.detail(preparationId);long actor=access.requirePermission("paiflow:publication:create");
        long space=checked.getLongValue("spaceId");access.requireSpace(space,"paiflow:publication:create",3,true);
        var app=apps.lock(checked.getString("applicationId"));
        var prepared=preparations.lock(preparationId);
        if(prepared==null || !Objects.equals(prepared.getOwnerUserId(),actor) || !"PENDING".equals(prepared.getState()) || !"MARKET".equals(prepared.getChannel()))throw new ServiceException("需要本人有效的市场发布准备",409);
        if(app==null || app.getDeleted()!=0 || !"READY".equals(app.getState()) || !Objects.equals(app.getRevision(),prepared.getApplicationRevision()) || !Objects.equals(app.getWorkflowVersionId(),prepared.getWorkflowVersionId()))throw new ServiceException("应用或固定版本已变化",409);
        if(readiness==null)throw new ServiceException("广场发布的当前资源预检尚未装配",503);readiness.verify(prepared,app);
        var agent=agents.find(prepared.getAgentId());
        if(agent==null || !Objects.equals(agent.getSpaceId(),space) || !Objects.equals(agent.getWorkflowId(),prepared.getWorkflowId()))throw new ServiceException("智能体绑定已失效",409);
        var row=new CatalogRecord();row.setAgentId(agent.getId());row.setSpaceId(space);row.setOwnerUserId(actor);row.setPreparationId(preparationId);
        row.setWorkflowVersionId(prepared.getWorkflowVersionId());row.setName(agent.getName());row.setDescription(agent.getDescription());row.setAvatar(agent.getAvatar());
        row.setCreatorName(identities.current().getUsername());row.setBotType(category==null?agent.getBotType():category);row.setVersion(agent.getVersion());row.setAllowCopy(allowCopy);row.setVisibility(visibility);row.setTagsJson(JSON.toJSONString(tags));
        access.requireSpace(space,"paiflow:publication:create",3,false);
        try {if(mapper.insert(row)!=1)throw new ServiceException("广场登记失败",500);}
        catch(org.springframework.dao.DuplicateKeyException duplicate){throw new ServiceException("该准备已经登记到广场",409);}
        return view(require(row.getId(),actor));
    }
    public List<CatalogRecord> publicationsForAgent(long agent,long space){long actor=access.requirePermission("paiflow:agent:query");access.requireSpace(space,"paiflow:agent:query",3,false);return mapper.byAgent(agent,space,actor);}
    /** 公开复制只复制被授权的固定版本；源模型/知识/工具不会由复制自动授权给目标成员。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject copy(long id,String targetSpace,String name){
        return copyInside(id,targetSpace,name,null);
    }
    /** 原工作流模板只覆盖BotCreateForm业务字段，源固定Canvas/版本/身份仍由本Service提供。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject copyTemplate(long id,String targetSpace,JSONObject form){
        var allowed=java.util.Set.of("name","botType","avatar","pcBackground","appBackground","botDesc","botTemplate","supportContext","supportDocument","supportSystem","accordStrictly","datasetList","maasDatasetList","promptType","prompt","prologue","inputExample","promptStructList","model","modelId","clientType","vcnCn","vcnEn","vcnSpeed","isSentence","openedTool","backgroundColor","promptSystem","supportUpload","botNameEn","botDescEn","prologueEn","inputExampleEn","clientHide","virtualBotType","virtualAgentId","style","background","virtualCharacter","maasBotId");
        if(form==null||!allowed.containsAll(form.keySet()))throw new ServiceException("模板新建只接受原BotCreateForm业务字段，不能替换固定流程或中心身份",400);
        return copyInside(id,targetSpace,form.getString("name"),JSON.parseObject(form.toJSONString(com.alibaba.fastjson2.JSONWriter.Feature.WriteMapNullValue)));
    }
    private JSONObject copyInside(long id,String targetSpace,String name,JSONObject templateForm){
        long actor=access.requirePermission("paiflow:agent:query");var row=require(id,actor);
        if(!Boolean.TRUE.equals(row.getAllowCopy()))throw new ServiceException("公开者没有允许复制该智能体",403);
        if(versions==null || agentService==null)throw new ServiceException("公开复制端口尚未装配",503);
        var fixed=versions.version(row.getWorkflowVersionId());
        if(fixed==null || fixed.getDebugMode()!=null || !Objects.equals(fixed.getSpaceId(),row.getSpaceId()))throw new ServiceException("公开固定版本不存在",409);
        String selected=name==null || name.isBlank()?(row.getName().length()>28?row.getName().substring(0,28):row.getName())+"_复制":name;
        var body=JSONObject.of("name",selected,"description",row.getDescription(),"avatar",row.getAvatar(),"botType",row.getBotType(),"engineProfile",fixed.getEngineProfile());
        var canvas=JSON.parseObject(fixed.getCanvasJson());clearInitiator(canvas);WorkflowJsonBoundary.check(canvas,"catalog/canvas",1024*1024);body.put("data",canvas);
        var advanced=JSON.parseObject(fixed.getAdvancedConfigJson());
        if(advanced!=null){body.put("advancedConfig",advanced);var prologue=advanced.getJSONObject("prologue");if(prologue!=null){body.put("prologue",prologue.get("prologueText"));body.put("inputExample",prologue.get("inputExample"));}body.put("appBackground",advanced.get("backgroundPic"));}
        body.put("flowConfig",JSON.parseObject(fixed.getFlowConfigJson()));
        if(templateForm!=null)body.putAll(templateForm);
        var copied=agentService.publicCopy(targetSpace,body);
        mapper.lock(id);var current=require(id,actor);if(!Boolean.TRUE.equals(current.getAllowCopy()) || !Objects.equals(current.getRevision(),row.getRevision()))throw new ServiceException("复制期间公开授权已变化",409);
        copied.put("sourceCatalogId",id);copied.put("sourceWorkflowVersionId",fixed.getId());copied.put("resourceAuthorizationStatus","requires_target_resource_binding");return copied;
    }
    static void clearInitiator(JSONObject canvas){
        PublicCanvasCopy.normalize(canvas,null);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void withdraw(long id,long revision){
        long actor=access.requirePermission("paiflow:publication:edit");var row=mapper.lock(id);
        if(row==null || !Objects.equals(row.getOwnerUserId(),actor))throw new ServiceException("广场登记不存在或不可访问",404);
        access.requireSpace(row.getSpaceId(),"paiflow:publication:edit",3,false);
        if(mapper.withdraw(id,actor,revision)!=1)throw new ServiceException("广场登记状态已变化",409);
    }
    private CatalogRecord require(long id,long actor){if(id<1)throw new ServiceException("广场智能体ID无效",400);var row=mapper.find(id,actor);if(row==null)throw new ServiceException("公开智能体不存在或已经下架",404);return row;}
    static List<Integer> categories(Integer type){
        if(type==null)return List.of();if(type<0)throw new ServiceException("分类参数无效",400);
        return switch(type){case 10->List.of(10,11,37,16,18);case 13->List.of(13,12,23,21);case 15->List.of(15,19,22,20,39);default->List.of(type);};
    }
    static JSONObject view(CatalogRecord row){return JSONObject.of("botId",row.getId(),"marketBotId",row.getId(),"botName",row.getName(),"botDesc",row.getDescription(),"avatar",row.getAvatar(),"botType",row.getBotType(),"version",row.getVersion(),"tags",JSON.parseArray(row.getTagsJson()),"visibility",row.getVisibility(),"isFavorite",Boolean.TRUE.equals(row.getFavorite()),"creatorName",row.getCreatorName(),"revision",row.getRevision(),"allowCopy",Boolean.TRUE.equals(row.getAllowCopy()),"chatId",null,"catalogStatus","listed","invocationStatus","requires_channel_publication");}
}
