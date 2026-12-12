package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.channel.wechat.WechatMessageCrypto;
import com.ruoyi.paiflow.channel.wechat.WechatMessageParser;
import com.ruoyi.paiflow.channel.wechat.WXBizMsgCrypt;
import com.ruoyi.paiflow.mapper.AgentMapper;
import com.ruoyi.paiflow.mapper.WechatBindingMapper;
import com.ruoyi.system.secret.ManagedSecretCrypto;
import com.ruoyi.system.secret.ManagedSecretService;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 原微信授权、更新、撤权、验证票据真实协议；回调验签/幂等和正式绑定由中心持有。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WechatCallbackService {
    public record CallbackEvent(String hash,String component,String authorizer,String type,long createdAt) {}
    public record Origin(long owner,long space,long agent,long agentRevision,long createdAt,String bindingKey,String rawBinding) {}
    public static final class Grant {
        final String accessToken,refreshToken,receiptHash;final int expiresIn;
        Grant(String access,String refresh,int expires,String hash){accessToken=access;refreshToken=refresh;expiresIn=expires;receiptHash=hash;}
    }
    private static final class Scope {
        final WechatRuntimeProperties.Profile profile;final ManagedSecretService.Resolved resolved;final JSONObject materials;
        Scope(WechatRuntimeProperties.Profile profile,ManagedSecretService.Resolved resolved,JSONObject materials){this.profile=profile;this.resolved=resolved;this.materials=materials;}
    }
    private final WechatRuntimeProperties properties;private final WechatPreauthorizationService provider;
    private final ManagedSecretService secrets;private final ManagedSecretCrypto crypto;private final RedisCache redis;
    private final WechatBindingMapper mapper;private final AgentMapper agents;private final AgentService agentViews;
    private final ResourceAccessService access;private final PlatformExecutionIdentity identities;
    private ObjectProvider<WechatCallbackService> selves;
    public WechatCallbackService(WechatRuntimeProperties properties,WechatPreauthorizationService provider,ManagedSecretService secrets,
            ManagedSecretCrypto crypto,RedisCache redis,WechatBindingMapper mapper,AgentMapper agents,AgentService agentViews,
            ResourceAccessService access,PlatformExecutionIdentity identities){this.properties=properties;this.provider=provider;this.secrets=secrets;this.crypto=crypto;this.redis=redis;this.mapper=mapper;this.agents=agents;this.agentViews=agentViews;this.access=access;this.identities=identities;}
    @org.springframework.beans.factory.annotation.Autowired public void useSelf(ObjectProvider<WechatCallbackService> selves){this.selves=selves;}

    public String challenge(String component,String signature,String timestamp,String nonce,String echo){
        time(timestamp,nonce);var scope=scope(component);if(echo==null || echo.length()>8192)throw fail("微信验证请求无效",400);
        try{return new WXBizMsgCrypt(material(scope.materials,"callbackToken"),material(scope.materials,"encodingAESKey"),scope.profile.getComponentAppId()).verifyUrl(signature,timestamp,nonce,echo);}
        catch(com.ruoyi.paiflow.channel.wechat.AesException invalid){throw fail("微信验证请求验签失败",403);}
    }
    public String receive(String component,String signature,String timestamp,String nonce,String body){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw fail("微信回调外呼不能持有业务事务",500);
        time(timestamp,nonce);if(body==null || body.getBytes(StandardCharsets.UTF_8).length>1024*1024)throw fail("微信回调正文无效或超限",413);
        var scope=scope(component);String clear;
        try{clear=new WechatMessageCrypto(material(scope.materials,"callbackToken"),material(scope.materials,"encodingAESKey"),scope.profile.getComponentAppId()).decryptMessage(signature,timestamp,nonce,body);}
        catch(IllegalArgumentException invalid){throw fail("微信回调验签或解密失败",403);}
        com.ruoyi.paiflow.channel.wechat.WechatAuthCallbackDto packet;try{packet=WechatMessageParser.parseAuthorizedMessage(clear);}catch(RuntimeException invalid){throw fail("微信回调XML无效",400);}
        if(!scope.profile.getComponentAppId().equals(packet.getAppId()))throw fail("微信回调平台身份不一致",403);
        String type=packet.getInfoType();if(type==null || type.length()>64)throw fail("微信回调类型无效",400);
        long created=positive(packet.getCreateTime(),"CreateTime");if(created>Instant.now().getEpochSecond()+60)throw fail("微信事件时间无效",400);
        String authorizer=packet.getAuthorizerAppid();boolean authorization=Set.of("authorized","updateauthorized").contains(type);
        if(authorization || "unauthorized".equals(type))appId(authorizer);
        String ticket="component_verify_ticket".equals(type)?WechatMessageParser.parseVerifyTicketMessage(clear):null;
        String code=authorization?packet.getAuthorizationCode():null;
        if(authorization)material(JSONObject.of("code",code),"code");if(ticket!=null)material(JSONObject.of("ticket",ticket),"ticket");
        String fingerprint=RunJsonBoundary.hashFull(JSONObject.of("component",scope.profile.getComponentAppId(),"authorizer",authorizer,"type",type,"createdAt",created,"authorizationCodeHash",code==null?null:ApiKeyService.hash(code),"ticketHash",ticket==null?null:ApiKeyService.hash(ticket)));
        var event=new CallbackEvent(fingerprint,scope.profile.getComponentAppId(),authorizer,type,created);
        // 已完成回调即使预绑定缓存已清理也能准确回读；不得再次兑换同一授权码。
        var prior=mapper.event(fingerprint);if(prior!=null && Set.of("APPLIED","IGNORED").contains(prior.get("state")))return "success";
        Origin origin=authorization?origin(scope,event,packet.getPreAuthCode()):null;
        var self=self();if(!self.reserve(event,origin))return "success";
        boolean dispatched=false;
        try{
            current(scope);
            if("component_verify_ticket".equals(type)){
                if(ticket==null)throw fail("微信验证票据缺失",400);
                String prefix=WechatPreauthorizationService.prefix(scope.profile,scope.resolved.metadata());
                var script=new org.springframework.data.redis.core.script.DefaultRedisScript<Long>("local old=redis.call('GET',KEYS[2]); if old and tonumber(cjson.decode(old))>=tonumber(cjson.decode(ARGV[2])) then return 0 end; redis.call('SET',KEYS[1],ARGV[1],'EX',43200); redis.call('SET',KEYS[2],ARGV[2],'EX',43200); return 1",Long.class);
                Object applied=redis.redisTemplate.execute(script,List.of(prefix+"component-verify-ticket",prefix+"component-ticket-time"),ticket,Long.toString(created));
                self.finish(event,applied instanceof Number n && n.longValue()==1?"APPLIED":"IGNORED","VERIFIED_TICKET",null);return "success";
            }
            if("unauthorized".equals(type)){self.revokeFromProvider(event);return "success";}
            if(!authorization){self.finish(event,"IGNORED","UNHANDLED_EVENT",null);return "success";}
            var old=mapper.binding(event.component(),event.authorizer());
            if(old!=null && created<=number(old,"lastEventAt")){self.finish(event,"IGNORED","OLDER_AUTHORIZATION",(String)old.get("id"));return "success";}
            verifyOrigin(scope,origin,event);
            String componentToken=provider.componentAccessToken(scope.profile,scope.resolved);
            dispatched=true;
            var response=provider.post(URI.create("https://api.weixin.qq.com/cgi-bin/component/api_query_auth?component_access_token="+URLEncoder.encode(componentToken,StandardCharsets.UTF_8)),JSONObject.of("component_appid",event.component(),"authorization_code",code),scope.profile);
            var info=response.getJSONObject("authorization_info");if(info==null || !event.authorizer().equals(info.getString("authorizer_appid")))throw fail("微信授权回读账号不一致",502);
            int expires=info.getIntValue("expires_in",-1);if(expires<1 || expires>86400)throw fail("微信授权令牌有效期无效",502);
            var grant=new Grant(material(info,"authorizer_access_token"),material(info,"authorizer_refresh_token"),expires,RunJsonBoundary.hashFull(response));
            identities.asUser(origin.owner(),()->{self.completeAuthorized(event,origin,grant,scope.profile,scope.resolved.metadata());return null;});
            var cleanup=new org.springframework.data.redis.core.script.DefaultRedisScript<Long>("if redis.call('GET',KEYS[1])==ARGV[1] then return redis.call('DEL',KEYS[1]) end; return 0",Long.class);
            redis.redisTemplate.execute(cleanup,List.of(origin.bindingKey()),origin.rawBinding());return "success";
        }catch(RuntimeException failure){self.finish(event,dispatched?"EFFECT_UNKNOWN":"FAILED",dispatched?"AUTHORIZATION_OUTCOME_UNCONFIRMED":"LOCAL_VALIDATION_FAILED",null);throw failure;}
    }
    @Transactional(rollbackFor=Exception.class,propagation=Propagation.REQUIRES_NEW,isolation=Isolation.READ_COMMITTED)
    public boolean reserve(CallbackEvent event,Origin origin){
        transaction();var old=mapper.event(event.hash());
        if(old!=null){if(Set.of("APPLIED","IGNORED").contains(old.get("state")))return false;if(mapper.retryPureEvent(event.hash(),LocalDateTime.now(ZoneOffset.UTC).minusMinutes(2))==1)return true;throw fail("微信回调正在处理或结果待核对，不重复请求授权码",409);}
        var row=new LinkedHashMap<String,Object>();row.put("eventHash",event.hash());row.put("componentAppId",event.component());row.put("authorizerAppId",event.authorizer());row.put("infoType",event.type());row.put("providerCreatedAt",event.createdAt());row.put("spaceId",origin==null?null:origin.space());row.put("ownerUserId",origin==null?null:origin.owner());row.put("agentId",origin==null?null:origin.agent());
        try{if(mapper.insertEvent(row)!=1)throw fail("微信回调预登记失败",500);}catch(org.springframework.dao.DuplicateKeyException duplicate){throw fail("微信回调已经登记，请等待原处理结果",409);}return true;
    }
    @Transactional(rollbackFor=Exception.class,propagation=Propagation.REQUIRES_NEW,isolation=Isolation.READ_COMMITTED)
    public void finish(CallbackEvent event,String state,String outcome,String binding){transaction();mapper.finishEvent(event.hash(),state,outcome,binding);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void completeAuthorized(CallbackEvent event,Origin origin,Grant grant,WechatRuntimeProperties.Profile expected,ManagedSecretService.Metadata metadata){
        transaction();var current=scope(event.component());if(!same(current.profile,expected) || current.resolved.metadata().rowVersion()!=metadata.rowVersion() || !Objects.equals(current.resolved.metadata().activeVersion(),metadata.activeVersion()))throw fail("微信渠道用途已变化，授权待核对",409);
        if(!same(provider.profile(origin.owner(),origin.space(),event.authorizer()),expected))throw fail("微信授权用途或准许范围已经撤回",409);
        verifyOwner(origin,true);var receipt=mapper.lockEvent(event.hash());if(receipt==null || !"PROCESSING".equals(receipt.get("state")))throw fail("微信回调处理来源已变化",409);
        var existing=mapper.lockBinding(event.component(),event.authorizer());
        if(existing!=null && (event.createdAt()<=number(existing,"lastEventAt") || origin.createdAt()<=number(existing,"localRevokedAt")))throw fail("旧授权事件不能恢复已撤回绑定",409);
        if(existing!=null && "AUTHORIZED".equals(existing.get("state")) && (number(existing,"agentId")!=origin.agent() || number(existing,"ownerUserId")!=origin.owner()))throw fail("该公众号已有其他有效绑定，须先明确解除",409);
        var accountBindings=mapper.byBot(origin.space(),origin.agent());if(accountBindings.size()>100)throw fail("微信绑定记录超出核对预算",413);
        if(accountBindings.stream().anyMatch(row->"AUTHORIZED".equals(row.get("state")) && !event.authorizer().equals(row.get("authorizerAppId"))))throw fail("该智能体已有其他有效公众号绑定",409);
        String id=existing==null?UUID.randomUUID().toString():(String)existing.get("id");int version=existing==null?1:Math.toIntExact(number(existing,"credentialVersion")+1);
        var envelope=crypto.encrypt("PLATFORM",alias(id),version,JSONObject.of("authorizerAccessToken",grant.accessToken,"authorizerRefreshToken",grant.refreshToken).toJSONString());
        var row=existing==null?new LinkedHashMap<String,Object>():new LinkedHashMap<>(existing);row.put("id",id);row.put("componentAppId",event.component());row.put("authorizerAppId",event.authorizer());row.put("spaceId",origin.space());row.put("ownerUserId",origin.owner());row.put("agentId",origin.agent());row.put("agentRevision",origin.agentRevision());row.put("credentialVersion",version);row.put("encryptionKeyId",envelope.keyId());row.put("tokenNonce",envelope.nonce());row.put("tokenCiphertext",envelope.ciphertext());row.put("accessExpiresAt",LocalDateTime.now(ZoneOffset.UTC).plusSeconds(grant.expiresIn));row.put("lastEventAt",event.createdAt());row.put("providerReceiptHash",grant.receiptHash);row.put("purposeAlias",metadata.alias());row.put("purposeVersion",metadata.activeVersion());
        verifyOwner(origin,false);if((existing==null?mapper.insertBinding(row):mapper.updateBinding(row))!=1)throw fail("微信正式绑定版本冲突",409);
        var saved=mapper.binding(event.component(),event.authorizer());if(saved==null || !"AUTHORIZED".equals(saved.get("state")) || number(saved,"agentId")!=origin.agent())throw fail("微信正式绑定回读失败",500);
        if(mapper.finishEvent(event.hash(),"APPLIED","AUTHORIZATION_CONFIRMED",id)!=1)throw fail("微信绑定与回调账本保存失败",500);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void revokeFromProvider(CallbackEvent event){
        transaction();var row=mapper.lockBinding(event.component(),event.authorizer());
        if(row==null){mapper.finishEvent(event.hash(),"APPLIED","NO_LOCAL_BINDING",null);return;}
        if(event.createdAt()<number(row,"lastEventAt")){mapper.finishEvent(event.hash(),"IGNORED","OLDER_REVOCATION",(String)row.get("id"));return;}
        if(mapper.revokeBinding((String)row.get("id"),number(row,"revision"),"PROVIDER_REVOKED",event.createdAt(),Math.max(number(row,"localRevokedAt"),event.createdAt()))!=1)throw fail("微信撤权绑定版本冲突",409);
        if(mapper.finishEvent(event.hash(),"APPLIED","PROVIDER_REVOCATION_CONFIRMED",(String)row.get("id"))!=1)throw fail("微信撤权回执保存失败",500);
    }
    public List<JSONObject> bindings(long bot,String header){agentViews.legacyDetail(bot,header);var agent=agentViews.detail(bot,null);access.requireSpace(agent.getLongValue("spaceId"),"paiflow:publication:query",3,false);var rows=mapper.byBot(agent.getLongValue("spaceId"),bot);if(rows.size()>100)throw fail("微信绑定记录超出预算",413);return rows.stream().map(row->JSONObject.of("id",row.get("id"),"authorizerAppId",row.get("authorizerAppId"),"componentAppId",row.get("componentAppId"),"authorizationState",row.get("state"),"revision",row.get("revision"),"accessExpiresAt",row.get("accessExpiresAt"),"isPublished",false,"publicationStatus","requires_message_channel_verification")).toList();}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void revokeLocal(String id,long revision){long actor=access.requirePermission("paiflow:publication:edit");var before=mapper.bindingById(id);if(before==null || number(before,"ownerUserId")!=actor)throw fail("微信绑定不存在或不可访问",404);access.requireSpace(number(before,"spaceId"),"paiflow:publication:edit",2,true);var row=mapper.lockBinding((String)before.get("componentAppId"),(String)before.get("authorizerAppId"));if(row==null || number(row,"ownerUserId")!=actor || number(row,"revision")!=revision)throw fail("微信绑定版本冲突",409);access.requireSpace(number(row,"spaceId"),"paiflow:publication:edit",2,false);if(access.requirePermission("paiflow:publication:edit")!=actor)throw fail("微信绑定撤回主体已变化",403);if(mapper.revokeBinding(id,revision,"LOCAL_REVOKED",number(row,"lastEventAt"),Instant.now().getEpochSecond())!=1)throw fail("微信绑定撤回失败",409);}
    private Origin origin(Scope scope,CallbackEvent event,String preAuthCode){String key=WechatPreauthorizationService.prefix(scope.profile,scope.resolved.metadata())+"pre-bind:"+event.authorizer();String raw=redis.getCacheObject(key);if(raw==null)throw fail("微信授权缺少有效预绑定，请重新授权",409);var value=JSON.parseObject(raw);var result=new Origin(positive(value.get("ownerUserId"),"ownerUserId"),positive(value.get("spaceId"),"spaceId"),positive(value.get("botId"),"botId"),AgentService.number(value.get("agentRevision"),"agentRevision",false),positive(value.get("createdAt"),"createdAt"),key,raw);if(!event.component().equals(value.getString("componentAppId")) || !event.authorizer().equals(value.getString("authorizerAppId")) || result.createdAt()>event.createdAt()+5 || preAuthCode!=null && !Objects.equals(ApiKeyService.hash(preAuthCode),value.getString("preAuthHash")))throw fail("微信预绑定来源与回调不一致",409);return result;}
    private void verifyOrigin(Scope scope,Origin origin,CallbackEvent event){var current=provider.profile(origin.owner(),origin.space(),event.authorizer());if(!same(current,scope.profile))throw fail("微信预绑定用途已经变化",409);identities.asUser(origin.owner(),()->{verifyOwner(origin,false);return null;});}
    private void verifyOwner(Origin origin,boolean lock){if(access.requirePermission("paiflow:publication:create")!=origin.owner())throw fail("微信绑定主体已变化",403);access.requireSpace(origin.space(),"paiflow:publication:create",3,lock);access.requireSpace(origin.space(),"paiflow:agent:query",3,false);var agent=lock?agents.lock(origin.agent()):agents.find(origin.agent());if(agent==null || agent.getDeleted()!=0 || !Objects.equals(agent.getSpaceId(),origin.space()) || !Objects.equals(agent.getRevision(),origin.agentRevision()))throw fail("微信预绑定的智能体或空间已经变化",409);}
    private Scope scope(String component){var profiles=properties.getProfiles().stream().filter(p->p.isEnabled() && p.isCallbackAllowed() && (component==null || component.equals(p.getComponentAppId()))).toList();if(profiles.size()!=1)throw fail("微信签名回调用途未配置或存在歧义",503);var profile=WechatPreauthorizationService.freeze(profiles.get(0));appId(profile.getComponentAppId());var resolved=secrets.resolve("AI",profile.getSecretAlias());WechatPreauthorizationService.checkPurpose(profile,resolved.metadata());JSONObject materials;try{materials=JSON.parseObject(resolved.value());}catch(RuntimeException invalid){throw fail("微信托管回调材料无效",503);}if(materials==null || !profile.getComponentAppId().equals(materials.getString("componentAppId")))throw fail("微信托管回调平台身份不一致",503);return new Scope(profile,resolved,materials);}
    private void current(Scope expected){var now=scope(expected.profile.getComponentAppId());if(!same(now.profile,expected.profile) || now.resolved.metadata().rowVersion()!=expected.resolved.metadata().rowVersion() || !Objects.equals(now.resolved.metadata().activeVersion(),expected.resolved.metadata().activeVersion()))throw fail("微信回调用途已经变化",409);}
    private WechatCallbackService self(){var service=selves==null?null:selves.getIfAvailable();if(service==null || service==this)throw fail("微信回调事务入口尚未装配",503);return service;}
    private static boolean same(WechatRuntimeProperties.Profile a,WechatRuntimeProperties.Profile b){return Objects.equals(a.getComponentAppId(),b.getComponentAppId()) && Objects.equals(a.getSecretAlias(),b.getSecretAlias()) && Objects.equals(a.getSecretProvider(),b.getSecretProvider()) && Objects.equals(a.getAllowedAddresses(),b.getAllowedAddresses()) && Objects.equals(a.getRedirectUrl(),b.getRedirectUrl());}
    private static long time(String timestamp,String nonce){long value=positive(timestamp,"timestamp");long now=Instant.now().getEpochSecond();if(value<now-1800 || value>now+60 || nonce==null || nonce.isBlank() || nonce.length()>128)throw fail("微信签名时间或nonce无效",403);return value;}
    private static long positive(Object value,String field){return AgentService.number(value,field,true);}
    private static void appId(String value){if(value==null || !value.matches("wx[A-Za-z0-9]{16}"))throw fail("微信AppID格式无效",400);}
    private static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    private static String material(JSONObject value,String key){return WechatPreauthorizationService.material(value,key);}
    private static String alias(String id){return "paiflow-wechat-binding:"+id;}
    private static void transaction(){if(!TransactionSynchronizationManager.isActualTransactionActive())throw fail("微信绑定和回调必须经中心事务",500);}
    private static ServiceException fail(String text,int code){return new ServiceException(text,code);}
}
