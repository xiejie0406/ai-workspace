package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.WechatBindingMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.UUID;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class WechatBindingMapperPersistenceTest {
    public static Timestamp utcNow(){return Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC));}
    @Test void actualSchemaKeepsPrimitiveCiphertextAndCallbackCasAndRevocationStates()throws Exception{
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");var schema=data.getConnection();
        try(var statement=schema.createStatement()){
            statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.WechatBindingMapperPersistenceTest.utcNow'");statement.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");statement.execute("CREATE TABLE paiflow_agent(id BIGINT PRIMARY KEY)");statement.execute("INSERT INTO paiflow_space VALUES(3)");statement.execute("INSERT INTO paiflow_agent VALUES(2)");
            String sql=Files.readString(Path.of("sql/042-paiflow-wechat-binding.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" CHARACTER SET ascii","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:sql.split(";"))if(!part.isBlank())statement.execute(part);
        }
        var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/WechatBindingMapper.xml")){new XMLMapperBuilder(input,config,"WechatBindingMapper.xml",config.getSqlFragments()).parse();}
        try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
            var mapper=session.getMapper(WechatBindingMapper.class);var event=new LinkedHashMap<String,Object>();event.put("eventHash","a".repeat(64));event.put("componentAppId","component");event.put("authorizerAppId","authorizer");event.put("infoType","authorized");event.put("providerCreatedAt",100L);event.put("spaceId",3L);event.put("ownerUserId",42L);event.put("agentId",2L);assertEquals(1,mapper.insertEvent(event));assertEquals("PROCESSING",mapper.event("a".repeat(64)).get("state"));assertEquals(0,mapper.retryPureEvent("a".repeat(64),LocalDateTime.now(ZoneOffset.UTC).plusHours(1)));
            var row=new LinkedHashMap<String,Object>();row.put("id","binding");row.put("componentAppId","component");row.put("authorizerAppId","authorizer");row.put("spaceId",3L);row.put("ownerUserId",42L);row.put("agentId",2L);row.put("agentRevision",0L);row.put("credentialVersion",1);row.put("encryptionKeyId","key-id");row.put("tokenNonce",new byte[]{1,2});row.put("tokenCiphertext",new byte[]{3,4,5});row.put("accessExpiresAt",LocalDateTime.now(ZoneOffset.UTC).plusHours(1));row.put("lastEventAt",100L);row.put("providerReceiptHash","b".repeat(64));row.put("purposeAlias","ai.paiflow.wechat");row.put("purposeVersion",1);assertEquals(1,mapper.insertBinding(row));
            var saved=mapper.binding("component","authorizer");assertArrayEquals(new byte[]{3,4,5},(byte[])saved.get("tokenCiphertext"));assertArrayEquals(new byte[]{1,2},(byte[])saved.get("tokenNonce"));assertEquals("AUTHORIZED",saved.get("state"));
            assertEquals(1,mapper.finishEvent("a".repeat(64),"APPLIED","AUTHORIZATION_CONFIRMED","binding"));assertEquals(0,mapper.finishEvent("a".repeat(64),"EFFECT_UNKNOWN","late_failure",null));
            assertEquals(0,mapper.revokeBinding("binding",9,"LOCAL_REVOKED",100,101));assertEquals(1,mapper.revokeBinding("binding",0,"LOCAL_REVOKED",100,101));session.clearCache();assertEquals("LOCAL_REVOKED",mapper.binding("component","authorizer").get("state"));assertEquals(1,mapper.revokeBinding("binding",1,"PROVIDER_REVOKED",102,102));session.clearCache();assertEquals("PROVIDER_REVOKED",mapper.binding("component","authorizer").get("state"));
        }finally{schema.close();}
    }
}
