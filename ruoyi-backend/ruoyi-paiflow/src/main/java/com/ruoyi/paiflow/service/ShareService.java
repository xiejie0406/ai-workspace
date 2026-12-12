package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.domain.AgentRecord;
import com.ruoyi.paiflow.mapper.AgentMapper;
import com.ruoyi.paiflow.mapper.ShareMapper;
import com.ruoyi.system.secret.ManagedSecretCrypto;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原分享标识及建会话流程；分享标识不绕过资源权限，不复制第二套会话或账号。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ShareService {
    private static final SecureRandom RANDOM=new SecureRandom();
    private final ShareMapper shares;
    private final AgentMapper agents;
    private final DefaultPersonalSpaceService defaults;
    private final ResourceAccessService access;
    private final ManagedSecretCrypto crypto;
    private final ConversationService conversations;
    public ShareService(ShareMapper shares,AgentMapper agents,DefaultPersonalSpaceService defaults,ResourceAccessService access,ManagedSecretCrypto crypto,ConversationService conversations){this.shares=shares;this.agents=agents;this.defaults=defaults;this.access=access;this.crypto=crypto;this.conversations=conversations;}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject create(String header,JSONObject body){
        RunJsonBoundary.check(body,16384);if(body==null||body.getIntValue("relateType",-1)!=0)throw error("当前分享类型仅支持原智能体会话",400);
        long id=RpaResourceService.positive(body.get("relateId"));long actor=access.requirePermission("paiflow:share:create");
        String recipients=recipients(body.get("allowedUserIds"));
        var agent=agent(header,id,true);current(actor,agent.getSpaceId(),"create",2);var existing=shares.active(agent.getSpaceId(),actor,id,agent.getRevision());
        if(existing.size()>100)throw error("此智能体的有效分享记录超出预算",413);
        for(var row:existing)if(valid(row,agent)&&Objects.equals(recipients,row.get("allowedUserIdsJson"))){current(actor,agent.getSpaceId(),"create",2);var result=disclosure(row);current(actor,agent.getSpaceId(),"create",2);return result;}
        var row=new LinkedHashMap<String,Object>();String token=token();String shareId=UUID.randomUUID().toString();
        var encrypted=crypto.encrypt("PLATFORM",alias(shareId),1,token);
        row.put("id",shareId);row.put("spaceId",agent.getSpaceId());row.put("ownerUserId",actor);row.put("agentId",id);row.put("agentRevision",agent.getRevision());row.put("tokenHash",ApiKeyService.hash(token));
        row.put("encryptionKeyId",encrypted.keyId());row.put("tokenNonce",encrypted.nonce());row.put("tokenCiphertext",encrypted.ciphertext());
        row.put("allowedUserIdsJson",recipients);
        row.put("expiresAt",LocalDateTime.now(ZoneOffset.UTC).plusDays(7));row.put("state","ACTIVE");row.put("revision",0L);
        current(actor,agent.getSpaceId(),"create",2);if(shares.insert(row)!=1)throw error("分享标识保存失败",500);current(actor,agent.getSpaceId(),"create",2);return response(row,token);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject accept(String header,String token){
        if(token==null||!token.matches("pfs_[A-Za-z0-9_-]{43}"))throw error("分享链接无效或已失效",404);
        var before=shares.byHash(ApiKeyService.hash(token));if(before==null)throw error("分享链接无效或已失效",404);
        // 先核当前平台权限/空间，再锁分享记录；令牌本身不授予空间成员资格。
        long recipient=access.requirePermission("paiflow:share:query");var current=agent(header,number(before,"agentId"),false);
        access.requireSpace(current.getSpaceId(),"paiflow:agent:query",3,true);
        var row=shares.lock(before.get("id").toString());if(!valid(row,current))throw error("分享链接已撤销、过期或源版本已变化",409);
        current(recipient,current.getSpaceId(),"query",3);
        var recipients=com.alibaba.fastjson2.JSON.parseArray((String)row.get("allowedUserIdsJson"));
        if(recipients==null||!recipients.isEmpty()&&recipients.stream().noneMatch(value->Long.toString(recipient).equals(value.toString())))throw error("此分享链接不允许当前接收人",403);
        var result=conversations.create(header,JSONObject.of("botId",current.getId()));
        current(recipient,current.getSpaceId(),"query",3);
        if(!valid(shares.find(row.get("id").toString()),agents.find(current.getId())))throw error("分享状态在接收期间发生变化",409);
        return result;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void revoke(String id,long expectedRevision){
        long actor=access.requirePermission("paiflow:share:edit");var before=shares.find(id);
        if(before==null||number(before,"ownerUserId")!=actor)throw error("分享记录不存在或不可访问",404);
        access.requireSpace(number(before,"spaceId"),"paiflow:share:edit",2,true);var row=shares.lock(id);
        if(row==null||number(row,"ownerUserId")!=actor||number(row,"revision")!=expectedRevision)throw error("分享记录版本冲突",409);
        current(actor,number(row,"spaceId"),"edit",2);
        if("REVOKED".equals(row.get("state")))return;
        if(shares.revoke(id,expectedRevision)!=1)throw error("分享撤销失败或版本冲突",409);
    }
    private AgentRecord agent(String header,long id,boolean edit){
        var selection=defaults.select(header,null,"paiflow:agent:query");Long space=defaults.existing(selection,"paiflow:agent:query");
        if(space==null)throw error("智能体不存在或不可访问",404);access.requireSpace(space,"paiflow:agent:query",edit?2:3,edit);
        var agent=edit?agents.lock(id):agents.find(id);if(agent==null||agent.getDeleted()!=0||!Objects.equals(agent.getSpaceId(),space))throw error("智能体不存在或不可访问",404);return agent;
    }
    private JSONObject disclosure(Map<String,Object> row){
        String token=crypto.decrypt("PLATFORM",alias(row.get("id").toString()),1,new ManagedSecretCrypto.Envelope((String)row.get("encryptionKeyId"),(byte[])row.get("tokenNonce"),(byte[])row.get("tokenCiphertext")));
        if(!Objects.equals(ApiKeyService.hash(token),row.get("tokenHash")))throw error("分享标识校验失败",503);return response(row,token);
    }
    static boolean valid(Map<String,Object> row,AgentRecord agent){return row!=null&&agent!=null&&Objects.equals(agent.getDeleted(),0)&&"ACTIVE".equals(row.get("state"))&&row.get("expiresAt") instanceof LocalDateTime expiry&&expiry.isAfter(LocalDateTime.now(ZoneOffset.UTC))&&number(row,"agentId")==agent.getId()&&number(row,"spaceId")==agent.getSpaceId()&&number(row,"agentRevision")==agent.getRevision();}
    private static JSONObject response(Map<String,Object> row,String token){return JSONObject.of("id",row.get("id"),"revision",row.get("revision"),"shareAgentKey",token,"expiresAt",row.get("expiresAt"),"accessMode","current-platform-permissions");}
    private static String alias(String id){return "paiflow-share:"+id;}
    private void current(long actor,long space,String operation,int role){String permission="paiflow:share:"+operation;if(access.requirePermission(permission)!=actor)throw error("分享操作主体已变化",403);access.requireSpace(space,permission,role,false);}
    static String recipients(Object raw){
        if(raw==null)return "[]";
        if(!(raw instanceof Collection<?> values)||values.isEmpty()||values.size()>100)throw error("指定分享接收人须为1至100人",400);
        var ids=new TreeSet<Long>();for(Object value:values){long id=RpaResourceService.positive(value);if(!ids.add(id))throw error("分享接收人不能重复",400);}
        return new com.alibaba.fastjson2.JSONArray(new ArrayList<>(ids)).toJSONString();
    }
    private static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    static String token(){byte[] bytes=new byte[32];RANDOM.nextBytes(bytes);return "pfs_"+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
}
