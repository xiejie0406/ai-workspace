package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import com.ruoyi.paiflow.channel.wechat.WXBizMsgCrypt;
import com.ruoyi.paiflow.channel.wechat.XMLParse;
import com.ruoyi.paiflow.domain.AgentRecord;
import com.ruoyi.paiflow.domain.SpaceRecord;
import com.ruoyi.paiflow.mapper.AgentMapper;
import com.ruoyi.paiflow.mapper.WechatBindingMapper;
import com.ruoyi.system.secret.ManagedSecretCrypto;
import com.ruoyi.system.secret.ManagedSecretService;
import com.ruoyi.system.service.ISysUserService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 实际原微信加密算法+正式Mapper/事务；Provider、Redis和平台密钥加密端口为隔离fixture。 */
public class WechatCallbackFlowTest {
    private static final String COMPONENT="wx1234567890abcdef",AUTHORIZER="wxabcdef1234567890",TOKEN="fixture-callback-token";
    private static final String KEY=Base64.getEncoder().withoutPadding().encodeToString(new byte[32]);
    private java.sql.Connection schema;private WechatCallbackService service;private WechatBindingMapper mapper;
    private final Map<String,String> cache=new ConcurrentHashMap<>();private final AtomicInteger external=new AtomicInteger();
    private final SysUser user=new SysUser();private WechatRuntimeProperties.Profile profile;
    private final ModelPrivateTransport transport=mock(ModelPrivateTransport.class);private final ManagedSecretCrypto crypto=mock(ManagedSecretCrypto.class);
    public static Timestamp utcNow(){return Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC));}
    @BeforeEach @SuppressWarnings({"unchecked","rawtypes"}) void setup()throws Exception{
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");schema=data.getConnection();
        try(var sql=schema.createStatement()){sql.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.WechatCallbackFlowTest.utcNow'");sql.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");sql.execute("CREATE TABLE paiflow_agent(id BIGINT PRIMARY KEY)");sql.execute("INSERT INTO paiflow_space VALUES(3)");sql.execute("INSERT INTO paiflow_agent VALUES(2)");String ddl=Files.readString(Path.of("sql/042-paiflow-wechat-binding.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" CHARACTER SET ascii","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())sql.execute(part);}
        var configuration=new Configuration(new Environment("test",new SpringManagedTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/WechatBindingMapper.xml")){new XMLMapperBuilder(input,configuration,"WechatBindingMapper.xml",configuration.getSqlFragments()).parse();}mapper=new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(configuration)).getMapper(WechatBindingMapper.class);
        var properties=new WechatRuntimeProperties();profile=new WechatRuntimeProperties.Profile();profile.setEnabled(true);profile.setAuthorizationAllowed(true);profile.setCallbackAllowed(true);profile.setComponentAppId(COMPONENT);profile.setSecretAlias("ai.paiflow.wechat");profile.setSecretProvider("wechat");profile.setRedirectUrl("https://callback.invalid/finish");profile.setAllowedUserIds(List.of(42L));profile.setAllowedSpaceIds(List.of(3L));profile.setAllowedAuthorizerAppIds(List.of(AUTHORIZER));properties.setProfiles(List.of(profile));
        var metadata=new ManagedSecretService.Metadata("ai.paiflow.wechat","AI","paiflow","wechat","wechat-thirdparty","json","fixture","ACTIVE",1,1L,LocalDateTime.now(ZoneOffset.UTC));var secrets=mock(ManagedSecretService.class);when(secrets.resolve("AI","ai.paiflow.wechat")).thenReturn(new ManagedSecretService.Resolved(metadata,JSONObject.of("componentAppId",COMPONENT,"componentAppSecret","fixture-secret","componentVerifyTicket","fixture-ticket","callbackToken",TOKEN,"encodingAESKey",KEY).toJSONString()));when(secrets.metadata("AI","ai.paiflow.wechat")).thenReturn(metadata);
        var redis=mock(RedisCache.class);redis.redisTemplate=mock(RedisTemplate.class);when(redis.getCacheObject(anyString())).thenAnswer(call->cache.get(call.getArgument(0)));when(redis.redisTemplate.execute(any(RedisScript.class),anyList(),anyString())).thenReturn(1L);
        var access=mock(ResourceAccessService.class);when(access.requirePermission(anyString())).thenAnswer(call->{assertNotNull(SecurityContextHolder.getContext().getAuthentication());return 42L;});when(access.requireSpace(eq(3L),anyString(),anyInt(),anyBoolean())).thenAnswer(call->{assertNotNull(SecurityContextHolder.getContext().getAuthentication());return new SpaceRecord();});
        var agents=mock(AgentMapper.class);var agent=new AgentRecord();agent.setId(2L);agent.setSpaceId(3L);agent.setOwnerUserId(42L);agent.setRevision(0L);agent.setDeleted(0);when(agents.find(2)).thenReturn(agent);when(agents.lock(2)).thenReturn(agent);
        user.setUserId(42L);user.setUserName("owner");user.setDelFlag("0");user.setStatus("0");var users=mock(ISysUserService.class);when(users.selectUserById(42L)).thenReturn(user);var details=mock(UserDetailsServiceImpl.class);when(details.createLoginUser(user)).thenAnswer(call->new LoginUser(42L,1L,user,Set.of("paiflow:publication:create","paiflow:agent:query")));
        var agentViews=mock(AgentService.class);var provider=new WechatPreauthorizationService(agentViews,access,properties,secrets,transport,redis);
        var target=new WechatCallbackService(properties,provider,secrets,crypto,redis,mapper,agents,agentViews,access,new PlatformExecutionIdentity(users,details));
        var factory=new ProxyFactory(target);factory.setProxyTargetClass(true);factory.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(data),new AnnotationTransactionAttributeSource()));service=(WechatCallbackService)factory.getProxy();var selves=mock(ObjectProvider.class);when(selves.getIfAvailable()).thenReturn(service);target.useSelf(selves);
        when(crypto.encrypt(eq("PLATFORM"),anyString(),anyInt(),anyString())).thenReturn(new ManagedSecretCrypto.Envelope("fixture-root",new byte[12],new byte[]{1,2,3,4}));
        when(transport.client(any(),eq(30),anyList())).thenAnswer(call->new OkHttpClient());when(transport.request(any(),any(),eq("POST"),isNull(),anyString())).thenAnswer(call->{external.incrementAndGet();return new Response.Builder().request(new Request.Builder().url(call.getArgument(1).toString()).build()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(ResponseBody.create("{}",okhttp3.MediaType.get("application/json"))).build();});
        when(transport.bounded(any(),eq(128*1024))).thenReturn(JSONObject.of("authorization_info",JSONObject.of("authorizer_appid",AUTHORIZER,"authorizer_access_token","private-access","authorizer_refresh_token","private-refresh","expires_in",7200)).toJSONString());
        cache.put(prefix()+"component-access-token","private-component-token");cache.put(prefix()+"pre-bind:"+AUTHORIZER,JSONObject.of("botId","2","spaceId","3","ownerUserId","42","authorizerAppId",AUTHORIZER,"componentAppId",COMPONENT,"agentRevision",0L,"preAuthHash",ApiKeyService.hash("pre-auth"),"createdAt",Instant.now().getEpochSecond()-2).toJSONString());
    }
    @AfterEach void close()throws Exception{SecurityContextHolder.clearContext();schema.close();}
    private static String prefix(){return "paiflow:wechat:"+COMPONENT+":v1:";}
    private record Signed(String signature,String timestamp,String body){}
    private Signed signed(String type,long created)throws Exception{String timestamp=Long.toString(Instant.now().getEpochSecond());String clear="<xml><AppId>"+COMPONENT+"</AppId><InfoType>"+type+"</InfoType><AuthorizerAppid>"+AUTHORIZER+"</AuthorizerAppid><AuthorizationCode>fixture-code</AuthorizationCode><PreAuthCode>pre-auth</PreAuthCode><CreateTime>"+created+"</CreateTime></xml>";String body=new WXBizMsgCrypt(TOKEN,KEY,COMPONENT).encryptMsg(clear,timestamp,"nonce");String signature=XMLParse.extract(body,new String[]{"MsgSignature"}).get("MsgSignature");return new Signed(signature,timestamp,body);}
    @Test void verifiedAuthorizationPersistsEncryptedBindingAndReplayAfterCacheCleanupDoesNotRedeemCodeAgain()throws Exception{
        var event=signed("authorized",Instant.now().getEpochSecond());var previous=SecurityContextHolder.getContext();assertEquals("success",service.receive(COMPONENT,event.signature,event.timestamp,"nonce",event.body));assertSame(previous,SecurityContextHolder.getContext());
        var row=mapper.binding(COMPONENT,AUTHORIZER);assertEquals("AUTHORIZED",row.get("state"));assertArrayEquals(new byte[]{1,2,3,4},(byte[])row.get("tokenCiphertext"));assertEquals(1,external.get());verify(crypto).encrypt(eq("PLATFORM"),startsWith("paiflow-wechat-binding:"),eq(1),contains("private-access"));
        cache.remove(prefix()+"pre-bind:"+AUTHORIZER);assertEquals("success",service.receive(COMPONENT,event.signature,event.timestamp,"nonce",event.body));assertEquals(1,external.get());assertEquals(0L,((Number)mapper.binding(COMPONENT,AUTHORIZER).get("revision")).longValue());
    }
    @Test void providerRevocationAppliesEvenIfPlatformOwnerWasDisabledAndOldAuthorizationCannotRestoreIt()throws Exception{
        long now=Instant.now().getEpochSecond();var authorization=signed("authorized",now);service.receive(COMPONENT,authorization.signature,authorization.timestamp,"nonce",authorization.body);user.setStatus("1");var revoked=signed("unauthorized",now+1);assertEquals("success",service.receive(COMPONENT,revoked.signature,revoked.timestamp,"nonce",revoked.body));assertEquals("PROVIDER_REVOKED",mapper.binding(COMPONENT,AUTHORIZER).get("state"));assertEquals("success",service.receive(COMPONENT,authorization.signature,authorization.timestamp,"nonce",authorization.body));assertEquals("PROVIDER_REVOKED",mapper.binding(COMPONENT,AUTHORIZER).get("state"));assertEquals(1,external.get());
    }
    @Test void authorizationUseRevokedDuringProviderCallNeverCreatesBinding()throws Exception{
        when(transport.bounded(any(),eq(128*1024))).thenAnswer(call->{profile.setAuthorizationAllowed(false);return JSONObject.of("authorization_info",JSONObject.of("authorizer_appid",AUTHORIZER,"authorizer_access_token","private-access","authorizer_refresh_token","private-refresh","expires_in",7200)).toJSONString();});
        var event=signed("authorized",Instant.now().getEpochSecond());assertThrows(ServiceException.class,()->service.receive(COMPONENT,event.signature,event.timestamp,"nonce",event.body));assertNull(mapper.binding(COMPONENT,AUTHORIZER));assertEquals(1,external.get());
        try(var statement=schema.createStatement();var rows=statement.executeQuery("SELECT state FROM paiflow_wechat_event")){assertTrue(rows.next());assertEquals("EFFECT_UNKNOWN",rows.getString(1));}
        profile.setAuthorizationAllowed(true);assertThrows(ServiceException.class,()->service.receive(COMPONENT,event.signature,event.timestamp,"nonce",event.body));assertEquals(1,external.get());
    }
    @Test void forgedSignatureAndStaleEnvelopeCannotWriteCallbackOrCallProvider()throws Exception{
        var event=signed("authorized",Instant.now().getEpochSecond());assertThrows(ServiceException.class,()->service.receive(COMPONENT,"0".repeat(40),event.timestamp,"nonce",event.body));assertThrows(ServiceException.class,()->service.receive(COMPONENT,event.signature,Long.toString(Instant.now().getEpochSecond()-1900),"nonce",event.body));assertEquals(0,external.get());try(var statement=schema.createStatement();var rows=statement.executeQuery("SELECT COUNT(*) FROM paiflow_wechat_event")){rows.next();assertEquals(0,rows.getInt(1));}
    }
}
