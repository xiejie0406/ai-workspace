package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.secret.ManagedSecretService;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import okhttp3.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class WechatPreauthorizationServiceTest {
    private final AgentService agents=mock(AgentService.class);private final ResourceAccessService access=mock(ResourceAccessService.class);
    private final WechatRuntimeProperties properties=new WechatRuntimeProperties();private final ManagedSecretService secrets=mock(ManagedSecretService.class);
    private final ModelPrivateTransport transport=mock(ModelPrivateTransport.class);private final RedisCache redis=mock(RedisCache.class);
    private WechatPreauthorizationService service(){return new WechatPreauthorizationService(agents,access,properties,secrets,transport,redis);}
    private WechatRuntimeProperties.Profile profile(){
        var p=new WechatRuntimeProperties.Profile();p.setEnabled(true);p.setAuthorizationAllowed(true);p.setCallbackAllowed(true);p.setComponentAppId("wx1234567890abcdef");p.setSecretAlias("managed-wechat");p.setSecretProvider("wechat");p.setRedirectUrl("https://callback.invalid/wechat?state=one&other=two");p.setAllowedUserIds(List.of(42L));p.setAllowedSpaceIds(List.of(3L));p.setAllowedAuthorizerAppIds(List.of("wxabcdef1234567890"));properties.setProfiles(List.of(p));
        when(agents.detail(9,null)).thenReturn(JSONObject.of("spaceId",3L,"revision",1L));when(agents.legacyDetail(9,"3")).thenReturn(JSONObject.of("spaceId",3L,"revision",1L));when(access.requirePermission("paiflow:publication:create")).thenReturn(42L);return p;
    }
    @Test void noConfiguredUseCannotCallWechatOrReadSecret(){when(agents.detail(9,null)).thenReturn(JSONObject.of("spaceId",3L,"revision",1));when(access.requirePermission("paiflow:publication:create")).thenReturn(42L);assertThrows(ServiceException.class,()->service().prepare(9,"3","wxabcdef1234567890"));verifyNoInteractions(secrets,transport,redis);}
    @Test void authorizationUrlEncodesAllParametersAndIsNotPublication(){String result=WechatPreauthorizationService.authorizationUrl("component","code+&","https://callback.invalid/a?x=1&y=2");assertTrue(result.contains("pre_auth_code=code%2B%26"));assertTrue(result.contains("redirect_uri=https%3A%2F%2Fcallback.invalid%2Fa%3Fx%3D1%26y%3D2"));}
    @Test @SuppressWarnings({"rawtypes","unchecked"}) void actualProtocolProjectionKeepsSecretsServerSideAndReturnsPendingAuthorization()throws Exception{
        profile();var metadata=new ManagedSecretService.Metadata("managed-wechat","AI","paiflow","wechat","wechat-thirdparty","json","WeChat","ACTIVE",1,4L,LocalDateTime.now());
        when(secrets.resolve("AI","managed-wechat")).thenReturn(new ManagedSecretService.Resolved(metadata,JSONObject.of("componentAppId","wx1234567890abcdef","componentAppSecret","private-component-secret","componentVerifyTicket","private-ticket").toJSONString()));when(secrets.metadata("AI","managed-wechat")).thenReturn(metadata);
        redis.redisTemplate=mock(RedisTemplate.class);when(redis.redisTemplate.execute(any(RedisScript.class),anyList(),anyString(),anyString(),anyString(),anyString())).thenReturn(1L);
        when(transport.client(any(),eq(30),anyList())).thenAnswer(call->new OkHttpClient());
        when(transport.request(any(),any(),eq("POST"),isNull(),anyString())).thenAnswer(call->new Response.Builder().request(new Request.Builder().url(((URI)call.getArgument(1)).toString()).build()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(ResponseBody.create("{}",MediaType.get("application/json"))).build());
        when(transport.bounded(any(),eq(128*1024))).thenReturn("{\"component_access_token\":\"private-component-token\",\"expires_in\":7200}","{\"pre_auth_code\":\"public-browser-code\"}");
        var result=service().prepare(9,"3","wxabcdef1234567890");assertEquals("AWAITING_AUTHORIZATION",result.getString("state"));assertFalse(result.getBooleanValue("isPublished"));assertEquals("requires_verified_callback",result.getString("bindingStatus"));assertFalse(result.toJSONString().contains("private-component-secret"));assertFalse(result.toJSONString().contains("private-ticket"));assertFalse(result.toJSONString().contains("private-component-token"));assertTrue(result.getString("authUrl").contains("public-browser-code"));verify(transport,times(2)).request(any(),any(),eq("POST"),isNull(),anyString());
    }
    @Test void mismatchedManagedPurposeCannotCallExternalPlatform(){profile();var metadata=new ManagedSecretService.Metadata("managed-wechat","AI","other-project","wechat","wechat-thirdparty","json","WeChat","ACTIVE",1,1L,LocalDateTime.now());when(secrets.resolve("AI","managed-wechat")).thenReturn(new ManagedSecretService.Resolved(metadata,"{}"));assertThrows(ServiceException.class,()->service().prepare(9,"3","wxabcdef1234567890"));verifyNoInteractions(transport,redis);}
}
