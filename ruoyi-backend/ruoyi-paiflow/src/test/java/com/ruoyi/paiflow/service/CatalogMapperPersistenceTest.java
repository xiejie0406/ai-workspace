package com.ruoyi.paiflow.service;

import com.ruoyi.paiflow.domain.CatalogRecord;
import com.ruoyi.paiflow.mapper.CatalogMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 随机内存库验证真实Mapper；不访问MySQL或执行部署。 */
public class CatalogMapperPersistenceTest {
    public static Timestamp utcNow(){return Timestamp.from(java.time.Instant.now());}
    @Test void onlyValidPublicLineageIsVisibleAndFavoritesAreUserScoped()throws Exception{
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        // H2常量IN约束保留建表Session的比较器；维持DDL连接直到检查结束，不删除或弱化约束。
        var schema=data.getConnection();
        try(var statement=schema.createStatement()){
            statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.CatalogMapperPersistenceTest.utcNow'");
            statement.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");
            statement.execute("CREATE TABLE paiflow_agent(id BIGINT PRIMARY KEY,deleted INT)");
            statement.execute("CREATE TABLE paiflow_workflow_version(id BIGINT PRIMARY KEY)");
            statement.execute("CREATE TABLE paiflow_application(id VARCHAR(36) PRIMARY KEY,state VARCHAR(16),deleted INT,workflow_version_id BIGINT,revision BIGINT)");
            statement.execute("CREATE TABLE paiflow_publication_preparation(id VARCHAR(36) PRIMARY KEY,application_id VARCHAR(36),agent_id BIGINT,state VARCHAR(16),channel VARCHAR(16),application_revision BIGINT)");
            String sql=Files.readString(Path.of("sql/036-paiflow-catalog.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");
            for(String ddl:sql.split(";"))if(!ddl.isBlank())statement.execute(ddl);
            statement.execute("INSERT INTO paiflow_space VALUES(3)");statement.execute("INSERT INTO paiflow_agent VALUES(2,0)");statement.execute("INSERT INTO paiflow_workflow_version VALUES(4)");
            statement.execute("INSERT INTO paiflow_application VALUES('app','READY',0,4,0)");statement.execute("INSERT INTO paiflow_publication_preparation VALUES('prepare','app',2,'PENDING','MARKET',0)");
        }
        var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));config.setMapUnderscoreToCamelCase(true);
        try(var input=getClass().getResourceAsStream("/mapper/paiflow/CatalogMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"CatalogMapper.xml",config.getSqlFragments()).parse();}
        try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
            var mapper=session.getMapper(CatalogMapper.class);var row=new CatalogRecord();row.setAgentId(2L);row.setSpaceId(3L);row.setOwnerUserId(42L);row.setWorkflowVersionId(4L);row.setPreparationId("prepare");row.setName("example");row.setDescription("visible");row.setVersion(3);row.setBotType(10);row.setAllowCopy(false);
            assertEquals(1,mapper.insert(row));assertNotNull(row.getId());assertEquals(1,mapper.count(42,List.of(10),"example",false));assertEquals(0,mapper.count(42,List.of(13),null,false));
            mapper.favorite(row.getId(),42);assertTrue(mapper.find(row.getId(),42).getFavorite());assertFalse(mapper.find(row.getId(),43).getFavorite());
            assertEquals(1,mapper.list(42,List.of(),null,true,0,20).size());assertEquals(0,mapper.list(43,List.of(),null,true,0,20).size());
            try(var connection=data.getConnection();var statement=connection.createStatement()){statement.execute("UPDATE paiflow_application SET revision=1");}
            session.clearCache();assertNull(mapper.find(row.getId(),42));assertEquals(0,mapper.count(42,List.of(),null,false));
            try(var connection=data.getConnection();var statement=connection.createStatement()){statement.execute("UPDATE paiflow_application SET revision=0");}
            session.clearCache();assertNotNull(mapper.find(row.getId(),42));
            assertEquals(0,mapper.withdraw(row.getId(),43,0));assertEquals(0,mapper.withdraw(row.getId(),42,8));
            try(var connection=data.getConnection();var statement=connection.createStatement()){statement.execute("UPDATE paiflow_application SET state='DISABLED'");}
            session.clearCache();assertNull(mapper.find(row.getId(),42));assertEquals(0,mapper.count(42,List.of(),null,true));
            try(var connection=data.getConnection();var statement=connection.createStatement()){statement.execute("UPDATE paiflow_application SET state='READY'");}
            session.clearCache();assertNotNull(mapper.find(row.getId(),42));assertEquals(1,mapper.withdraw(row.getId(),42,0));session.clearCache();assertNull(mapper.find(row.getId(),42));
            assertEquals(1,mapper.unfavorite(row.getId(),42));
        }finally{schema.close();}
    }
}
