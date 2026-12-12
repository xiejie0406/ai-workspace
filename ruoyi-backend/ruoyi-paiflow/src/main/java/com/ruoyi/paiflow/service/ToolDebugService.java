package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ToolDebugMapper;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原独立工具调试不伪造成Workflow Run；先持久化唯一快照/操作，再走同一受控只读出口。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class ToolDebugService {
    private final ToolService tools;private final ToolDebugCatalog catalog;private final ToolDebugMapper mapper;private final ResourceAccessService access;private final ManagedToolProducer producer;
    private ObjectProvider<ToolDebugService> selves;
    private PlatformExecutionIdentity identities;
    @org.springframework.beans.factory.annotation.Autowired public void useIdentity(PlatformExecutionIdentity identities){this.identities=identities;}
    public ToolDebugService(ToolService tools,ToolDebugCatalog catalog,ToolDebugMapper mapper,ResourceAccessService access,ManagedToolProducer producer){this.tools=tools;this.catalog=catalog;this.mapper=mapper;this.access=access;this.producer=producer;}
    @org.springframework.beans.factory.annotation.Autowired public void useSelf(ObjectProvider<ToolDebugService> selves){this.selves=selves;}
    public record Reservation(Map<String,Object> row,boolean created){}
    public Object debug(String header,String requestKey,JSONObject body) {
        if(TransactionSynchronizationManager.isActualTransactionActive())throw error("工具调试外呼不能持有数据库事务",500);
        if(body==null)throw error("调试请求不能为空",400);WorkflowJsonBoundary.check(body,"request",1024*1024);
        if(requestKey==null || !requestKey.matches("[A-Za-z0-9_-]{8,128}"))throw error("调试需要8至128位稳定请求标识",400);
        long id=AgentService.number(body.get("id"),"id",true);Long revision=AgentService.optionalRevision(body.get("revision"),"revision");if(revision==null)throw error("调试须携带已读取的工具revision",409);
        Long space=tools.scope(header,body.get("spaceId"),"paiflow:tool:query",false);if(space==null)throw error("调试工具尚未保存",409);
        long owner=access.requirePermission("paiflow:tool:query");var detail=tools.detail(id,space,true);String operation=body.getString("operationId");if(operation==null)operation=detail.getString("operationId");
        String version=body.getString("version");String hash=RunJsonBoundary.hashFull(JSONObject.of("spaceId",space,"request",body));
        var reservation=self().reserve(id,space,owner,revision,version,operation,requestKey,hash,body);var row=reservation.row();
        if(!reservation.created())return result(row);
        ToolOperationService.Outcome outcome;
        try{var fixed=self().prepare(row.get("id").toString(),owner);var payload=JSON.parseObject(row.get("payloadJson").toString());outcome=producer.invoke(fixed,owner,payload,()->{try{if(identities==null)return false;return identities.asUser(owner,()->{self().prepare(row.get("id").toString(),owner);return true;});}catch(RuntimeException unavailable){return false;}});}
        catch(RuntimeException failure){outcome=new ToolOperationService.Outcome(null,"authorization",false);}
        var completed=self().finish(row.get("id").toString(),owner,outcome);owned(completed.get("id").toString(),owner);return result(completed);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public Reservation reserve(long tool,long space,long owner,long revision,String version,String operation,String key,String hash,JSONObject request) {
        transaction();String id=UUID.randomUUID().toString();var fixed=catalog.current(tool,space,owner,revision,version,operation,id,true);
        if(access.requirePermission("paiflow:tool:query")!=owner)throw error("调试主体已变化",403);
        var old=mapper.request(owner,tool,key);if(old!=null){if(!hash.equals(old.get("requestHash")))throw error("调试请求标识已用于不同正文",409);return new Reservation(old,false);}
        var payload=ToolDebugProtocol.payload(fixed,request);RunJsonBoundary.check(payload,2*1024*1024);
        var row=new LinkedHashMap<String,Object>();row.put("id",id);row.put("ownerUserId",owner);row.put("spaceId",space);row.put("toolId",tool);row.put("toolRevision",revision);row.put("sourceVersion",version);row.put("operationId",operation);row.put("requestKey",key);row.put("requestHash",hash);row.put("resourceId",fixed.resourceId());row.put("configurationHash",fixed.configurationHash());row.put("descriptorJson",fixed.descriptor().toJSONString(JSONWriter.Feature.WriteMapNullValue));row.put("configurationJson",fixed.configuration().toJSONString(JSONWriter.Feature.WriteMapNullValue));row.put("payloadJson",payload.toJSONString(JSONWriter.Feature.WriteMapNullValue));row.put("state","RUNNING");
        if(mapper.insert(row)!=1)throw error("调试快照保存失败",500);return new Reservation(row,true);
    }
    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public ToolRuntimeCatalog.Fixed prepare(String id,long owner) {
        var row=owned(id,owner);if(!"RUNNING".equals(row.get("state")))throw error("调试已经结束，不能重复发送",409);
        var fixed=catalog.current(number(row,"toolId"),number(row,"spaceId"),owner,number(row,"toolRevision"),(String)row.get("sourceVersion"),(String)row.get("operationId"),id,false);
        if(!Objects.equals(fixed.resourceId(),row.get("resourceId")) || !Objects.equals(fixed.configurationHash(),row.get("configurationHash")) || !ToolSchema.same(fixed.descriptor(),JSON.parseObject((String)row.get("descriptorJson"))) || !ToolSchema.same(fixed.configuration(),JSON.parseObject((String)row.get("configurationJson"))))throw error("工具调试固定快照已改变",409);
        return fixed;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public Map<String,Object> finish(String id,long owner,ToolOperationService.Outcome outcome) {
        transaction();var row=mapper.find(id);if(row==null || number(row,"ownerUserId")!=owner)throw error("调试记录不存在",404);if(!"RUNNING".equals(row.get("state")))return row;
        String state=outcome.sendAttempted()?"EFFECT_UNKNOWN":"FAILED",failure=outcome.failureKind(),response=null;
        if(outcome.response()!=null){RunJsonBoundary.check(outcome.response(),2*1024*1024);int code=outcome.response().getJSONObject("header").getIntValue("code");state=code==0?"COMPLETED":"FAILED";failure=code==0?null:"provider";response=outcome.response().toJSONString(JSONWriter.Feature.WriteMapNullValue);}
        if(mapper.finish(id,state,response,failure)!=1)throw error("调试状态已经变化",409);row=new LinkedHashMap<>(row);row.put("state",state);row.put("responseJson",response);row.put("failureKind",failure);return row;
    }
    private Map<String,Object> owned(String id,long owner){var row=mapper.find(id);if(row==null || number(row,"ownerUserId")!=owner || access.requirePermission("paiflow:tool:query")!=owner)throw error("调试记录不存在或不可访问",404);access.requireSpace(number(row,"spaceId"),"paiflow:tool:query",3,false);return row;}
    private static Object result(Map<String,Object> row) {
        if(!"COMPLETED".equals(row.get("state")))throw error("EFFECT_UNKNOWN".equals(row.get("state"))?"工具外部结果待核对，不重复发送":"RUNNING".equals(row.get("state"))?"工具调试正在处理，不重复发送":"工具调试失败："+row.get("failureKind"),409);
        var response=JSON.parseObject((String)row.get("responseJson"));var payload=response.getJSONObject("payload");var item=payload==null?null:payload.getJSONObject("text");if(item==null)return null;var text=item.getString("text");try{return JSON.parse(text);}catch(RuntimeException nonJson){return text;}
    }
    private ToolDebugService self(){var self=selves==null?null:selves.getIfAvailable();if(self==null || self==this)throw error("工具调试事务入口尚未装配",503);return self;}
    private static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    private static void transaction(){if(!TransactionSynchronizationManager.isActualTransactionActive())throw error("工具调试缺少中心事务",500);}
}
