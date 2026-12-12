package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.ApiKeyRecord;
import com.ruoyi.paiflow.mapper.ApiKeyMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.Date;
import java.util.UUID;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class ApiKeyMapperPersistenceTest {
    public static Timestamp utcNow(){return Timestamp.from(java.time.Instant.now());}
    @Test void quotaIsAtomicAndBindingsStayPinnedWhileSecretsRemainHashed()throws Exception{
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        var schema=data.getConnection();
        try(var statement=schema.createStatement()){
            statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.ApiKeyMapperPersistenceTest.utcNow'");
            statement.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");statement.execute("CREATE TABLE paiflow_application(id VARCHAR(36) PRIMARY KEY)");statement.execute("CREATE TABLE paiflow_run(id VARCHAR(36) PRIMARY KEY)");statement.execute("CREATE TABLE paiflow_workflow_version(id BIGINT PRIMARY KEY)");statement.execute("CREATE TABLE paiflow_publication_preparation(id VARCHAR(36) PRIMARY KEY,state VARCHAR(16),channel VARCHAR(16))");
            var sql=Files.readString(Path.of("sql/038-paiflow-api-key.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" CHARACTER SET ascii","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String ddl:sql.split(";"))if(!ddl.isBlank())statement.execute(ddl);
            statement.execute("INSERT INTO paiflow_space VALUES(3)");statement.execute("INSERT INTO paiflow_application VALUES('app'),('other')");statement.execute("INSERT INTO paiflow_run VALUES('run')");statement.execute("INSERT INTO paiflow_workflow_version VALUES(8)");statement.execute("INSERT INTO paiflow_publication_preparation VALUES('prepare','PENDING','API')");
        }
        var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));
        try(var input=getClass().getResourceAsStream("/mapper/paiflow/ApiKeyMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"ApiKeyMapper.xml",config.getSqlFragments()).parse();}
        try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
            var mapper=session.getMapper(ApiKeyMapper.class);String token=ApiKeyService.token();var row=new ApiKeyRecord();row.setId("key");row.setSpaceId(3L);row.setOwnerUserId(42L);row.setName("test");row.setTokenHash(ApiKeyService.hash(token));row.setTokenPrefix(token.substring(0,12));row.setRequestLimit(1L);row.setWindowSeconds(60L);row.setWindowStartedAt(new Date());assertEquals(1,mapper.insert(row));assertNotNull(mapper.byHash(ApiKeyService.hash(token)));
            mapper.bind("key","app",8);assertTrue(mapper.bound("key","app",8));assertFalse(mapper.bound("key","app",9));mapper.bind("key","other",8);assertFalse(mapper.bound("key","other",8));
            assertEquals(1,mapper.consume("key",new Date()));assertEquals(0,mapper.consume("key",new Date()));mapper.resetWindow("key",new Date());assertEquals(1,mapper.consume("key",new Date()));
            mapper.publish("app","prepare",8,2,42,1,new Date());var publication=mapper.publication("app");assertNotNull(publication);assertEquals(1,mapper.consumePublication("app",new Date(),new Date(System.currentTimeMillis()-60000)));assertEquals(0,mapper.consumePublication("app",new Date(),new Date(System.currentTimeMillis()-60000)));assertEquals(1,mapper.consumePublication("app",new Date(System.currentTimeMillis()+61000),new Date(System.currentTimeMillis()+1000)));assertEquals(8,((Number)publication.get("workflowVersionId")).intValue());
            mapper.link("key","app","request_123","a".repeat(64),"run");assertEquals("run",mapper.request("key","request_123").get("runId"));
            mapper.unpublish("app",42);session.clearCache();assertNull(mapper.publication("app"));assertEquals(1,mapper.revoke("key",0));session.clearCache();assertNull(mapper.byHash(ApiKeyService.hash(token)));
        }finally{schema.close();}
    }
}
