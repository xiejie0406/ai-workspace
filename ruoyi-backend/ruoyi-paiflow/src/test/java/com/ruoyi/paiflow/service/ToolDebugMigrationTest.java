package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.ToolDebugMapper;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.h2.jdbcx.JdbcDataSource;
import org.mybatis.spring.*;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

public class ToolDebugMigrationTest {
    Connection schema;ToolDebugService service;ToolDebugMapper mapper;ManagedToolProducer producer;ToolDebugCatalog catalog;AtomicInteger sends;ToolRuntimeCatalog.Fixed fixed;
    public static Timestamp utcNow(){return Timestamp.from(Instant.now());}
    static ToolRuntimeCatalog.Fixed fixed(){var schema=JSONObject.of("type","object","properties",new JSONObject());var op=JSONObject.of("operationId","lookup","parameters",new JSONArray(List.of(JSONObject.of("name","q","in","query","required",true,"schema",JSONObject.of("type","string")))),"responses",JSONObject.of("200",JSONObject.of("content",JSONObject.of("application/json",JSONObject.of("schema",schema)))));var api=JSONObject.of("openapi","3.0.0","servers",new JSONArray(List.of(JSONObject.of("url","https://approved.invalid"))),"paths",JSONObject.of("/lookup",JSONObject.of("get",op)));var configuration=JSONObject.of("legacyAppId","app","effectClass","read","openApiSchema",api);var descriptor=JSONObject.of("kind","tool","provider","spark-link","version","9","pluginId","plugin","operationId","lookup","legacyVersion","V1.0","legacyAppId","app","effectClass","read","openApiSchema",api,"enabled",true);return new ToolRuntimeCatalog.Fixed("tool:2:version:9:operation:bG9va3Vw",descriptor,configuration,2,9,3,42,"hash");}
    JSONObject body(){return JSONObject.of("id",2,"revision",0,"version","V1.0","method","GET","endPoint","https://approved.invalid/lookup","webSchema",JSONObject.of("toolRequestInput",new JSONArray(List.of(JSONObject.of("name","q","location","query","type","string","dft","fixture")))));}
    @BeforeEach @SuppressWarnings("unchecked") void setup()throws Exception {
        var db=new JdbcDataSource();db.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");schema=db.getConnection();
        try(var sql=schema.createStatement()){sql.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.ToolDebugMigrationTest.utcNow'");sql.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");sql.execute("CREATE TABLE paiflow_tool(id BIGINT PRIMARY KEY)");sql.execute("INSERT INTO paiflow_space VALUES(3)");sql.execute("INSERT INTO paiflow_tool VALUES(2)");String ddl=Files.readString(Path.of("sql/050-paiflow-tool-debug.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" CHARACTER SET ascii","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())sql.execute(part);}
        var config=new Configuration(new Environment("isolated",new SpringManagedTransactionFactory(),db));try(var input=getClass().getResourceAsStream("/mapper/paiflow/ToolDebugMapper.xml")){new XMLMapperBuilder(input,config,"debug",config.getSqlFragments()).parse();}mapper=new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(config)).getMapper(ToolDebugMapper.class);
        var tools=mock(ToolService.class);when(tools.scope(any(),any(),eq("paiflow:tool:query"),eq(false))).thenReturn(3L);when(tools.detail(2,3L,true)).thenReturn(JSONObject.of("operationId","lookup"));var access=mock(ResourceAccessService.class);when(access.requirePermission("paiflow:tool:query")).thenReturn(42L);
        catalog=mock(ToolDebugCatalog.class);fixed=fixed();when(catalog.current(anyLong(),anyLong(),anyLong(),anyLong(),any(),anyString(),anyString(),anyBoolean())).thenReturn(fixed);
        producer=mock(ManagedToolProducer.class);sends=new AtomicInteger();when(producer.invoke(any(),eq(42L),any(),any())).thenAnswer(call->{sends.incrementAndGet();return new ToolOperationService.Outcome(ManagedToolProducer.envelope(fixed,0,"Success",JSONObject.of("value","actual")),null,true);});
        var target=new ToolDebugService(tools,catalog,mapper,access,producer);var factory=new ProxyFactory(target);factory.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(db),new AnnotationTransactionAttributeSource()));service=(ToolDebugService)factory.getProxy();var selves=mock(ObjectProvider.class);when(selves.getIfAvailable()).thenReturn(service);target.useSelf(selves);
    }
    @AfterEach void close()throws Exception{schema.close();}
    @Test void originalFourPositionProtocolUsesValuesAndRejectsBrowserEndpointOrCredentials(){var request=body();var payload=ToolDebugProtocol.payload(fixed,request);assertEquals("fixture",ToolSchema.decode(payload.getJSONObject("payload").getJSONObject("message").get("query")).get("q"));request.put("endPoint","https://attacker.invalid");assertThrows(ServiceException.class,()->ToolDebugProtocol.payload(fixed,request));var forged=body();forged.put("authInfo","private-token");assertThrows(ServiceException.class,()->ToolDebugProtocol.payload(fixed,forged));}
    @Test void durableIdempotentDebugReplaysSameResultAndNeverChargesAnotherExternalCall(){var request=body();assertEquals("actual",((JSONObject)service.debug("3","request_123",request)).get("value"));assertEquals("actual",((JSONObject)service.debug("3","request_123",request)).get("value"));assertEquals(1,sends.get());var changed=body();changed.put("name","different-request");assertEquals(409,assertThrows(ServiceException.class,()->service.debug("3","request_123",changed)).getCode());assertEquals(1,sends.get());assertEquals("COMPLETED",mapper.request(42,2,"request_123").get("state"));}
    @Test void unknownExternalOutcomeIsDurableAndSameRequestNeverResends(){when(producer.invoke(any(),eq(42L),any(),any())).thenAnswer(call->{sends.incrementAndGet();return new ToolOperationService.Outcome(null,"transport",true);});assertThrows(ServiceException.class,()->service.debug("3","request_123",body()));assertEquals("EFFECT_UNKNOWN",mapper.request(42,2,"request_123").get("state"));assertThrows(ServiceException.class,()->service.debug("3","request_123",body()));assertEquals(1,sends.get());}
    @Test void deniedCurrentProfileCreatesNoLedgerAndNoExternalCall(){when(catalog.current(anyLong(),anyLong(),anyLong(),anyLong(),any(),anyString(),anyString(),anyBoolean())).thenThrow(new ServiceException("用途已撤销",403));assertThrows(ServiceException.class,()->service.debug("3","request_123",body()));assertNull(mapper.request(42,2,"request_123"));verifyNoInteractions(producer);}
    @Test void temporaryDraftGetsOnlyDebugSnapshotAndStillRequiresExactApprovedProfile(){var tools=mock(com.ruoyi.paiflow.mapper.ToolMapper.class);var runtime=mock(ToolRuntimeCatalog.class);var row=new HashMap<String,Object>();row.put("id",2L);row.put("spaceId",3L);row.put("ownerUserId",42L);row.put("enabled",1);row.put("temporary",1);row.put("revision",0L);row.put("pluginId","plugin");row.put("configurationJson",fixed.configuration().toJSONString());when(tools.find(2)).thenReturn(row);var actual=new ToolDebugCatalog(tools,runtime,mock(ResourceAccessService.class));var snapshot=actual.current(2,3,42,0,null,"lookup","debug-id",false);assertEquals("tool-debug:debug-id",snapshot.resourceId());assertEquals(0,snapshot.versionId());verify(runtime).profile(snapshot,42);verify(runtime,never()).bindCurrent(anyLong(),anyString(),anyString(),anyString(),anyString());}
    @Test void temporaryWriteOperationCannotUseDebugEntryEvenWhenProfileExists(){var tools=mock(com.ruoyi.paiflow.mapper.ToolMapper.class);var runtime=mock(ToolRuntimeCatalog.class);var config=JSON.parseObject(fixed.configuration().toJSONString());config.put("effectClass","write");when(tools.find(2)).thenReturn(Map.of("id",2L,"spaceId",3L,"ownerUserId",42L,"enabled",1,"temporary",1,"revision",0L,"pluginId","plugin","configurationJson",config.toJSONString()));var actual=new ToolDebugCatalog(tools,runtime,mock(ResourceAccessService.class));assertEquals(403,assertThrows(ServiceException.class,()->actual.current(2,3,42,0,null,"lookup","debug-id",false)).getCode());verify(runtime,never()).profile(any(),anyLong());}
}
