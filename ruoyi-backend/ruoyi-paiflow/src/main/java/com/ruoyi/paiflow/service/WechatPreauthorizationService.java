package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.secret.ManagedSecretService;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 移植原getPreAuthCode/getComponentAccessToken/buildAuthUrl；得到预授权地址不表示已绑定或已发布。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WechatPreauthorizationService {
    private final AgentService agents;private final ResourceAccessService access;private final WechatRuntimeProperties properties;
    private final ManagedSecretService secrets;private final ModelPrivateTransport transport;private final RedisCache redis;
    public WechatPreauthorizationService(AgentService agents,ResourceAccessService access,WechatRuntimeProperties properties,ManagedSecretService secrets,ModelPrivateTransport transport,RedisCache redis){this.agents=agents;this.access=access;this.properties=properties;this.secrets=secrets;this.transport=transport;this.redis=redis;}
    public JSONObject prepare(long bot,String header,String authorizerAppId){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new ServiceException("微信预授权不能持有业务事务进行外呼",500);
        if(authorizerAppId==null || !authorizerAppId.matches("wx[A-Za-z0-9]{16}"))throw new ServiceException("微信公众号AppID格式无效",400);
        agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);long space=agent.getLongValue("spaceId"),owner=access.requirePermission("paiflow:publication:create");access.requireSpace(space,"paiflow:publication:create",3,false);
        var profile=freeze(profile(owner,space,authorizerAppId));var resolved=secrets.resolve("AI",profile.getSecretAlias());var metadata=resolved.metadata();checkPurpose(profile,metadata);
        JSONObject materials;try{materials=JSON.parseObject(resolved.value());}catch(RuntimeException invalid){throw new ServiceException("微信托管材料格式无效",503);}if(materials==null || !profile.getComponentAppId().equals(materials.getString("componentAppId")))throw new ServiceException("微信托管材料与第三方平台身份不一致",503);
        String prefix="paiflow:wechat:"+profile.getComponentAppId()+":v"+metadata.activeVersion()+":";
        String bindingKey=prefix+"pre-bind:"+authorizerAppId;String old=redis.getCacheObject(bindingKey);if(old!=null)checkBinding(JSON.parseObject(old),bot,space,owner);
        String cacheKey=prefix+"pre-auth:"+owner+":"+space+":"+bot+":"+authorizerAppId;
        String code=redis.getCacheObject(cacheKey);
        if(code==null){
            String componentToken=componentAccessToken(profile,resolved);
            var response=post(URI.create("https://api.weixin.qq.com/cgi-bin/component/api_create_preauthcode?component_access_token="+encode(componentToken)),JSONObject.of("component_appid",profile.getComponentAppId()),profile);code=material(response,"pre_auth_code");redis.setCacheObject(cacheKey,code,5,TimeUnit.SECONDS);
        }
        // 原服务会打印token/回执；这里仅回读当前用途与平台权限，不记录私密材料。
        var current=secrets.metadata("AI",profile.getSecretAlias());checkPurpose(profile,current);
        if(current.rowVersion()!=metadata.rowVersion() || !Objects.equals(current.activeVersion(),metadata.activeVersion()))throw new ServiceException("微信托管用途已经轮换，请重新发起授权",409);
        var selected=profile(owner,space,authorizerAppId);if(!Objects.equals(selected.getRedirectUrl(),profile.getRedirectUrl()) || !Objects.equals(selected.getSecretAlias(),profile.getSecretAlias()) || !Objects.equals(selected.getComponentAppId(),profile.getComponentAppId()) || !Objects.equals(selected.getSecretProvider(),profile.getSecretProvider()) || !Objects.equals(selected.getAllowedAddresses(),profile.getAllowedAddresses()))throw new ServiceException("微信渠道用途已变化",409);
        var refreshed=agents.legacyDetail(bot,header);if(!Objects.equals(refreshed.getLong("revision"),agent.getLong("revision")))throw new ServiceException("预授权期间智能体已变化",409);access.requireSpace(space,"paiflow:publication:create",3,false);if(access.requirePermission("paiflow:publication:create")!=owner)throw new ServiceException("微信预授权主体已变化",403);
        var binding=JSONObject.of("botId",Long.toString(bot),"spaceId",Long.toString(space),"ownerUserId",Long.toString(owner),"authorizerAppId",authorizerAppId,"componentAppId",profile.getComponentAppId(),"agentRevision",agent.getLong("revision"),"preAuthHash",ApiKeyService.hash(code),"createdAt",java.time.Instant.now().getEpochSecond());
        // 平台FastJson2 serializer将String值/ARGV编码为JSON字符串；先解平台包装再解绑定JSON，ID保持字符串防止Lua双精度截断。
        var script=new org.springframework.data.redis.core.script.DefaultRedisScript<Long>("local old=redis.call('GET',KEYS[1]); if old then local p=cjson.decode(old); if type(p)=='string' then p=cjson.decode(p) end; if p.botId~=cjson.decode(ARGV[2]) or p.spaceId~=cjson.decode(ARGV[3]) or p.ownerUserId~=cjson.decode(ARGV[4]) then return 0 end end; redis.call('SET',KEYS[1],ARGV[1],'EX',1800); return 1",Long.class);
        Object stored=redis.redisTemplate.execute(script,java.util.List.of(bindingKey),binding.toJSONString(),Long.toString(bot),Long.toString(space),Long.toString(owner));
        if(!(stored instanceof Number number) || number.longValue()!=1)throw new ServiceException("该微信公众号存在其他有效预绑定",409);
        return JSONObject.of("authUrl",authorizationUrl(profile.getComponentAppId(),code,profile.getRedirectUrl()),"preAuthCode",code,"state","AWAITING_AUTHORIZATION","isPublished",false,"bindingStatus","requires_verified_callback");
    }
    WechatRuntimeProperties.Profile profile(long owner,long space,String app){var values=properties.getProfiles().stream().filter(p->p.isEnabled() && p.isAuthorizationAllowed() && p.getAllowedUserIds().contains(owner) && p.getAllowedSpaceIds().contains(space) && p.getAllowedAuthorizerAppIds().contains(app)).toList();if(values.size()!=1)throw new ServiceException("微信第三方平台用途未配置或存在歧义",503);var result=values.get(0);if(result.getComponentAppId()==null || !result.getComponentAppId().matches("wx[A-Za-z0-9]{16}"))throw new ServiceException("微信第三方平台AppID无效",503);URI redirect;try{redirect=URI.create(result.getRedirectUrl());}catch(RuntimeException invalid){throw new ServiceException("微信回调入口未配置",503);}if(!"https".equals(redirect.getScheme()) || redirect.getHost()==null || redirect.getUserInfo()!=null || redirect.getFragment()!=null)throw new ServiceException("微信回调入口必须为固定HTTPS地址",503);return result;}
    JSONObject post(URI target,JSONObject body,WechatRuntimeProperties.Profile profile){var client=transport.client(target,30,profile.getAllowedAddresses());try(var response=transport.request(client,target,"POST",null,body.toJSONString())){if(response.code()!=200)throw new ServiceException("微信第三方平台请求失败",502);var packet=JSON.parseObject(transport.bounded(response,128*1024));if(packet==null || packet.getIntValue("errcode",0)!=0)throw new ServiceException("微信第三方平台未确认成功",502);return packet;}catch(java.io.IOException | com.alibaba.fastjson2.JSONException invalid){throw new ServiceException("微信第三方平台响应无效",502);}finally{ModelPrivateTransport.close(client);}}
    static String authorizationUrl(String component,String code,String redirect){return "https://mp.weixin.qq.com/cgi-bin/componentloginpage?component_appid="+encode(component)+"&pre_auth_code="+encode(code)+"&redirect_uri="+encode(redirect)+"&auth_type=1";}
    private static String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    static String material(JSONObject object,String key){Object value=object.get(key);if(!(value instanceof String text) || text.isBlank() || text.length()>16384 || text.chars().anyMatch(Character::isISOControl))throw new ServiceException("微信托管材料或平台回执缺少必要字段",503);return text;}
    static void checkPurpose(WechatRuntimeProperties.Profile profile,ManagedSecretService.Metadata metadata){if(!"ACTIVE".equals(metadata.status()) || !"paiflow".equals(metadata.projectCode()) || !Objects.equals(profile.getSecretProvider(),metadata.providerCode()) || !"wechat-thirdparty".equals(metadata.capabilityCode()) || !"json".equals(metadata.authMode()))throw new ServiceException("微信托管密钥用途不匹配",503);}
    private static void checkBinding(JSONObject binding,long bot,long space,long owner){if(binding==null || binding.getLongValue("botId")!=bot || binding.getLongValue("spaceId")!=space || binding.getLongValue("ownerUserId")!=owner)throw new ServiceException("该微信公众号存在其他有效预绑定",409);}
    static WechatRuntimeProperties.Profile freeze(WechatRuntimeProperties.Profile source){var p=new WechatRuntimeProperties.Profile();p.setEnabled(source.isEnabled());p.setAuthorizationAllowed(source.isAuthorizationAllowed());p.setCallbackAllowed(source.isCallbackAllowed());p.setComponentAppId(source.getComponentAppId());p.setSecretAlias(source.getSecretAlias());p.setSecretProvider(source.getSecretProvider());p.setRedirectUrl(source.getRedirectUrl());p.setAllowedUserIds(java.util.List.copyOf(source.getAllowedUserIds()));p.setAllowedSpaceIds(java.util.List.copyOf(source.getAllowedSpaceIds()));p.setAllowedAuthorizerAppIds(java.util.List.copyOf(source.getAllowedAuthorizerAppIds()));p.setAllowedAddresses(java.util.List.copyOf(source.getAllowedAddresses()));return p;}
    String componentAccessToken(WechatRuntimeProperties.Profile profile,ManagedSecretService.Resolved resolved){
        checkPurpose(profile,resolved.metadata());JSONObject materials;
        try{materials=JSON.parseObject(resolved.value());}catch(RuntimeException invalid){throw new ServiceException("微信托管材料格式无效",503);}
        if(materials==null || !profile.getComponentAppId().equals(materials.getString("componentAppId")))throw new ServiceException("微信托管材料与第三方平台身份不一致",503);
        String prefix=prefix(profile,resolved.metadata()),tokenKey=prefix+"component-access-token";
        String token=redis.getCacheObject(tokenKey);if(token!=null)return token;
        String ticket=redis.getCacheObject(prefix+"component-verify-ticket");if(ticket==null)ticket=material(materials,"componentVerifyTicket");
        var response=post(URI.create("https://api.weixin.qq.com/cgi-bin/component/api_component_token"),JSONObject.of("component_appid",profile.getComponentAppId(),"component_appsecret",material(materials,"componentAppSecret"),"component_verify_ticket",ticket),profile);
        token=material(response,"component_access_token");int ttl=Math.min(response.getIntValue("expires_in",7200),6900);if(ttl<1)throw new ServiceException("微信平台访问令牌有效期无效",502);redis.setCacheObject(tokenKey,token,ttl,TimeUnit.SECONDS);return token;
    }
    static String prefix(WechatRuntimeProperties.Profile profile,ManagedSecretService.Metadata metadata){return "paiflow:wechat:"+profile.getComponentAppId()+":v"+metadata.activeVersion()+":";}

}
