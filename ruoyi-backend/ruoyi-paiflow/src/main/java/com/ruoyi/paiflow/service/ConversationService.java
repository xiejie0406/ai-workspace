package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.AgentRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原会话根/分支迁入中心；正式调用关联同一应用Run，不生成第二套执行结果。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ConversationService {
    private final ConversationMapper mapper;
    private final AgentMapper agents;
    private final ResourceAccessService access;
    private final DefaultPersonalSpaceService defaults;
    private final ApplicationService applications;
    private final RunService runs;
    private WorkflowService workflows;
    private org.springframework.beans.factory.ObjectProvider<RunHistoryService> histories;private WorkflowMapper workflowMapper;
    @org.springframework.beans.factory.annotation.Autowired public void useHistory(org.springframework.beans.factory.ObjectProvider<RunHistoryService> value,WorkflowMapper mapper){histories=value;workflowMapper=mapper;}

    @org.springframework.beans.factory.annotation.Autowired
    public void useWorkflows(WorkflowService workflows){this.workflows=workflows;}
    public ConversationService(ConversationMapper mapper,AgentMapper agents,ResourceAccessService access,DefaultPersonalSpaceService defaults,ApplicationService applications,RunService runs){
        this.mapper=mapper;this.agents=agents;this.access=access;this.defaults=defaults;this.applications=applications;this.runs=runs;
    }
    public List<JSONObject> list(String header){
        var scope=defaults.select(header,null,"paiflow:chat:query");Long space=defaults.existing(scope,"paiflow:chat:query");if(space==null)return List.of();
        var rows=mapper.list(space,scope.ownerUserId());if(rows.size()>1000)throw error("会话列表超过预算",413);
        var result=new ArrayList<JSONObject>();
        for(var row:rows){var agent=agent(number(row,"agentId"),space);result.add(view(row,agent,false));}
        current(space,scope.ownerUserId(),"query",false);return result;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject create(String header,JSONObject body){
        RunJsonBoundary.check(body,16384);long bot=positive(body.get("botId"));
        var selection=defaults.select(header,null,"paiflow:chat:create");Long space=defaults.existing(selection,"paiflow:chat:create");if(space==null)throw error("智能体空间不存在",404);
        current(space,selection.ownerUserId(),"create",true);var agent=agent(bot,space);
        var old=mapper.latestRoot(space,selection.ownerUserId(),bot);
        if(old!=null){
            // 原入口复用既有可用根窗口；用户删过的窗口按原规则恢复所属树，不重建Run。
            if(number(old,"deleted")==1){mapper.restore(number(old,"id"),selection.ownerUserId());old=mapper.find(number(old,"id"));}
            return view(old,agent,true);
        }
        String title=title(body.get("chatListName"),body.getIntValue("showType")==2?"New Chat":"New Chat Window");
        var row=insert(space,selection.ownerUserId(),bot,null,null,title,0);
        if(mapper.setRoot(number(row,"id"))!=1)throw error("会话根保存失败",500);
        return view(mapper.find(number(row,"id")),agent,false);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject restart(String header,long chatId){
        var before=require(header,chatId,"create",true,false);long root=number(before,"rootChatId");
        var latest=mapper.latestBranch(root,number(before,"ownerUserId"));if(latest==null)throw error("会话分支索引缺失",409);
        var agent=agent(number(latest,"agentId"),number(latest,"spaceId"));
        // 原空分支可复用；已有实际应用Run的分支保留原记录，新建子分支。
        if(number(latest,"enabled")==1&&mapper.countRuns(number(latest,"id"),number(latest,"ownerUserId"))==0)return view(latest,agent,true);
        var row=insert(number(latest,"spaceId"),number(latest,"ownerUserId"),number(latest,"agentId"),root,number(latest,"id"),"New Chat Window",(int)number(latest,"sticky"));
        return view(row,agent,false);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public boolean delete(String header,long chatId){
        var row=require(header,chatId,"remove",true,false);long root=number(row,"rootChatId");
        return mapper.deleteTree(root,number(row,"ownerUserId"))>0;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject clear(String header,long chatId,long botId){
        var row=require(header,chatId,"remove",true,false);
        if(number(row,"agentId")!=botId)throw error("清空对象不属于此智能体会话",404);
        var agent=agent(botId,number(row,"spaceId"));
        if(mapper.countRuns(chatId,number(row,"ownerUserId"))==0)return view(row,agent,false);
        current(number(row,"spaceId"),number(row,"ownerUserId"),"create",true);
        if(mapper.deleteTree(number(row,"rootChatId"),number(row,"ownerUserId"))<1)throw error("旧会话清空状态保存失败",409);
        // 原clear与restart不同：有消息时删旧树并建新根；保留旧Run及审计，不宣告停止。
        var created=insert(number(row,"spaceId"),number(row,"ownerUserId"),botId,null,null,"New Chat Window",0);
        if(mapper.setRoot(number(created,"id"))!=1)throw error("新会话根保存失败",500);
        return view(mapper.find(number(created,"id")),agent,false);
    }
    /** 独立于旧消息流适配的正式接线：当前会话→同Agent应用→固定版本Run，所有写入同事务。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public RunService.View invoke(String header,long chatId,String applicationId,String key,JSONObject body){
        RunJsonBoundary.fields(body,Set.of("applicationRevision","input"),Set.of("timeoutSeconds"));RunJsonBoundary.check(body,RunProtocolLimits.INPUT_BYTES);
        if(key==null||!key.matches("[A-Za-z0-9_-]{8,128}"))throw error("会话运行需要8至128位幂等编号",400);
        var row=require(header,chatId,"run",true,false);var application=applications.detail(applicationId);
        if(application.get("botId")==null||application.getLongValue("botId")!=number(row,"agentId")||application.getLongValue("spaceId")!=number(row,"spaceId"))throw error("应用不属于当前会话智能体和空间",409);
        String hash=RunJsonBoundary.hashFull(JSONObject.of("applicationId",applicationId,"request",body));var old=mapper.request(chatId,key);
        if(old!=null){
            if(!hash.equals(old.get("requestHash"))||number(old,"ownerUserId")!=number(row,"ownerUserId")||number(old,"spaceId")!=number(row,"spaceId"))throw error("会话幂等请求冲突",409);
            var existing=runs.detail((String)old.get("runId"));if(existing.workflowVersionId()!=number(old,"workflowVersionId"))throw error("会话运行关联损坏",409);return existing;
        }
        if(!"READY".equals(application.get("state")))throw error("会话应用尚未绑定可调用固定版本",409);
        String appKey=RunJsonBoundary.hashFull(JSONObject.of("chatId",chatId,"requestKey",key));
        var result=applications.invoke(applicationId,body.getLong("applicationRevision"),body.getJSONObject("input"),appKey,body.getIntValue("timeoutSeconds",300));
        var link=new LinkedHashMap<String,Object>();link.put("chatId",chatId);link.put("runId",result.runId());link.put("spaceId",row.get("spaceId"));link.put("ownerUserId",row.get("ownerUserId"));link.put("applicationId",applicationId);link.put("workflowVersionId",result.workflowVersionId());link.put("requestKey",key);link.put("requestHash",hash);
        if(mapper.link(link)!=1||mapper.touch(chatId)!=1)throw error("会话运行关联保存失败",500);
        if(number(row,"rootChatId")!=chatId&&mapper.touch(number(row,"rootChatId"))!=1)throw error("根会话更新失败",500);
        var history=histories==null?null:histories.getIfAvailable();if(history!=null)history.bindConversation(result.runId(),mapper,workflowMapper);
        current(number(row,"spaceId"),number(row,"ownerUserId"),"run",false);return result;
    }
    public JSONObject detail(String header,long id){var row=require(header,id,"query",false,false);return view(row,agent(number(row,"agentId"),number(row,"spaceId")),false);}
    /** 中心消息/分享端口复用同一会话归属检查，不能用浏览器记录建立另一套所有权。 */
    public Map<String,Object> authorizedRecord(String header,long id,String operation,boolean lock){return require(header,id,operation,lock,false);}
    public JSONObject botInfo(String header,long botId,String requestedVersion){
        var selected=defaults.select(header,null,"paiflow:chat:query");Long space=defaults.existing(selected,"paiflow:chat:query");if(space==null)throw error("会话智能体空间不存在",404);
        var agent=agent(botId,space);var chat=mapper.latestRoot(space,selected.ownerUserId(),botId);if(chat==null||number(chat,"deleted")!=0)return null;
        long root=number(chat,"id");var branch=mapper.latestBranch(root,selected.ownerUserId());
        if(branch==null||number(branch,"rootChatId")!=root||number(branch,"spaceId")!=space||number(branch,"ownerUserId")!=selected.ownerUserId()||number(branch,"agentId")!=botId||number(branch,"enabled")!=1||number(branch,"deleted")!=0)throw error("当前会话分支归属或状态不一致",409);
        chat=branch;
        JSONObject config=agent.getConfigJson()==null?new JSONObject():JSON.parseObject(agent.getConfigJson());
        var result=JSONObject.of("chatId",chat.get("id"),"botId",agent.getId(),"botName",agent.getName(),"botDesc",agent.getDescription(),"avatar",agent.getAvatar(),"version",agent.getVersion(),"mine",Objects.equals(agent.getOwnerUserId(),selected.ownerUserId()));
        result.put("rootChatId",root);
        for(String key:List.of("prologue","inputExample","supportContext","model","pc_background","supportUploadConfig","openedTool"))if(config.containsKey(key))result.put(key,config.get(key));
        String requested=requestedVersion==null||Set.of("","undefined","null").contains(requestedVersion)?null:requestedVersion;
        var candidates=applications.legacyList(header).stream().filter(app->"READY".equals(app.get("state"))&&app.get("botId")!=null&&app.getLongValue("botId")==botId&&app.getLongValue("spaceId")==space&&
            (requested==null||Objects.equals(requested,String.valueOf(app.get("workflowVersionId"))))).toList();
        var bindings=new JSONArray();for(var app:candidates)bindings.add(JSONObject.of("applicationId",app.get("id"),"applicationRevision",app.get("revision"),"workflowVersionId",app.get("workflowVersionId")));
        result.put("applicationCandidates",bindings);result.put("applicationBindingStatus",candidates.size()==1?"bound":candidates.isEmpty()?"unconfigured":"selection_required");
        if(candidates.size()==1){var app=candidates.getFirst();result.put("applicationId",app.get("id"));result.put("applicationRevision",app.get("revision"));result.put("workflowVersionId",app.get("workflowVersionId"));}
        current(space,selected.ownerUserId(),"query",false);return result;
    }
    /** 原/workflow/web/info读取当前画布节点目录，不是get-bot-info或正式执行回执的别名。 */
    public JSONObject workflowWebInfo(String header,long botId){
        var selected=defaults.select(header,null,"paiflow:chat:query");Long space=defaults.existing(selected,"paiflow:chat:query");if(space==null)throw error("智能体空间不存在",404);
        var agent=agent(botId,space);var config=agent.getConfigJson()==null?new JSONObject():JSON.parseObject(agent.getConfigJson());var result=JSONObject.of("openedTool",config.get("openedTool"));
        if(agent.getWorkflowId()==null){result.put("config",null);return result;}
        if(workflows==null)throw error("工作流画布读取端口尚未装配",503);
        var detail=workflows.detail(agent.getWorkflowId(),space);JSONObject canvas;
        try{Object data=detail.get("data");canvas=data instanceof JSONObject object?object:JSON.parseObject((String)data);}catch(RuntimeException ex){throw error("当前画布配置格式无效",409);}
        var nodes=canvas==null?null:canvas.getJSONArray("nodes");if(nodes==null)throw error("当前画布缺少节点目录",409);var types=new JSONArray();
        for(Object raw:nodes){if(!(raw instanceof JSONObject node))throw error("当前画布节点格式无效",409);String id=node.getString("id");if(id==null)continue;int separator=id.indexOf("::");if(separator<1)continue;String type=id.substring(0,separator);
            if("spark-llm".equalsIgnoreCase(type)){var data=node.getJSONObject("data");var params=data==null?null:data.getJSONObject("nodeParam");types.add(params==null?null:params.get("serviceId"));}else types.add(type);
        }
        result.put("config",types);current(space,selected.ownerUserId(),"query",false);return result;
    }
    private Map<String,Object> require(String header,long id,String operation,boolean lock,boolean deleted){
        if(id<1)throw error("会话编号无效",400);String permission="paiflow:chat:"+operation;var selected=defaults.select(header,null,permission);Long space=defaults.existing(selected,permission);
        if(space==null)throw error("会话不存在或不可访问",404);current(space,selected.ownerUserId(),operation,lock);
        var row=lock?mapper.lock(id):mapper.find(id);
        if(row==null||number(row,"spaceId")!=space||number(row,"ownerUserId")!=selected.ownerUserId()||!deleted&&number(row,"deleted")!=0)throw error("会话不存在或不可访问",404);
        if(!"remove".equals(operation)&&number(row,"enabled")!=1)throw error("会话已停用",409);agent(number(row,"agentId"),space);return row;
    }
    private void current(long space,long owner,String operation,boolean lock){String permission="paiflow:chat:"+operation;if(access.requirePermission(permission)!=owner)throw error("会话当前主体已变化",403);access.requireSpace(space,permission,3,lock);}
    private AgentRecord agent(long id,long space){access.requireSpace(space,"paiflow:agent:query",3,false);var row=agents.find(id);if(row==null||row.getDeleted()!=0||row.getSpaceId()!=space)throw error("会话智能体不存在或不可访问",404);return row;}
    private Map<String,Object> insert(long space,long owner,long agent,Long root,Long parent,String title,int sticky){
        var row=new LinkedHashMap<String,Object>();row.put("spaceId",space);row.put("ownerUserId",owner);row.put("agentId",agent);row.put("rootChatId",root);row.put("parentChatId",parent);row.put("title",title);row.put("sticky",sticky);
        if(mapper.insert(row)!=1)throw error("会话保存失败",500);var saved=mapper.find(number(row,"id"));if(saved==null)throw error("会话保存回读失败",500);return saved;
    }
    static JSONObject view(Map<String,Object> row,AgentRecord agent,boolean reused){
        var result=new JSONObject(row);result.remove("ownerUserId");result.remove("spaceId");result.remove("agentId");
        result.put("uid",IdentityMappingService.legacyUid(number(row,"ownerUserId")));result.put("botId",agent.getId());result.put("botName",agent.getName());result.put("botDesc",agent.getDescription());result.put("botAvatar",agent.getAvatar());if(agent.getBotType()!=null)result.put("botType",String.valueOf(agent.getBotType()));
        result.put("enable",row.get("enabled"));result.put("isDelete",row.get("deleted"));result.put("isOldBlankList",reused);result.put("version",agent.getVersion());result.put("invocationStatus","requires_fixed_application");return result;
    }
    static String title(Object value,String fallback){if(value==null||value instanceof String s&&s.isBlank())return fallback;if(!(value instanceof String s)||s.chars().anyMatch(Character::isISOControl))throw error("会话标题无效",400);return s.substring(0,Math.min(16,s.length()));}
    static long positive(Object value){if(value==null||!value.toString().matches("[1-9][0-9]{0,18}"))throw error("会话智能体编号无效",400);try{return Long.parseLong(value.toString());}catch(NumberFormatException ex){throw error("会话智能体编号无效",400);}}
    static long number(Map<String,Object> row,String key){if(!(row.get(key) instanceof Number n))throw error("会话关联数据不完整",500);return n.longValue();}
}
