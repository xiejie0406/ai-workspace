package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.KnowledgeAclMapper;
import java.util.*;
import java.nio.file.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class KnowledgeAclMapperPersistenceTest {
 @Test void actualAclScopesRecipientsAndRunSpacesWithCasRevocationAndTypedOldSource()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");try(var schema=ds.getConnection()){try(var st=schema.createStatement()){st.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.CatalogMapperPersistenceTest.utcNow'");st.execute("CREATE TABLE paiflow_knowledge_repo(id BIGINT PRIMARY KEY,space_id BIGINT,owner_user_id BIGINT,deleted INT,visibility INT)");st.execute("INSERT INTO paiflow_knowledge_repo VALUES(53,3,42,0,1)");String ddl=Files.readString(Path.of("sql/076-paiflow-knowledge-acl.sql")).replaceAll("(?m)^--.*$","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())st.execute(part);}
   var c=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));try(var in=getClass().getResourceAsStream("/mapper/paiflow/KnowledgeAclMapper.xml")){new XMLMapperBuilder(in,c,"KnowledgeAclMapper",c.getSqlFragments()).parse();}try(var session=new SqlSessionFactoryBuilder().build(c).openSession(true)){var m=session.getMapper(KnowledgeAclMapper.class);var r=new HashMap<String,Object>(Map.of("sourceRepoId",53,"sourceSpaceId",3,"sourceOwnerUserId",42,"targetUserId",43,"targetRunSpaceId",4));assertEquals(1,m.insert(r));long id=((Number)r.get("id")).longValue();assertEquals(id,((Number)m.grant(53,43,4).get("id")).longValue());assertNull(m.grant(53,43,5));assertNull(m.grant(53,44,4));assertEquals(List.of(53L),m.visibleRepositories(43,4));assertTrue(m.visibleRepositories(43,5).isEmpty());assertEquals(1,m.revoke(id,0));assertEquals(0,m.revoke(id,0));assertNull(m.grant(53,43,4));assertEquals(1,m.activate(id,1));assertEquals(2L,((Number)m.grant(53,43,4).get("revision")).longValue());r.put("targetRunSpaceId",0);r.remove("id");assertEquals(1,m.insert(r));assertNotNull(m.grant(53,43,99));assertEquals(id,((Number)m.grant(53,43,4).get("id")).longValue(),"准确Run空间授权优先且各自保留epoch");
    var source=new HashMap<String,Object>();source.put("sourceInstance","original");source.put("legacyId",1);source.put("legacyOwnerUid","old-owner");source.put("legacyTargetUid","old-recipient");source.put("aclId",id);source.put("sourceHash","a".repeat(64));source.put("importedBy",42);assertEquals(1,m.insertSource(source));assertNull(m.source("another",1));assertEquals(id,((Number)m.source("original",1).get("aclId")).longValue());assertThrows(Exception.class,()->m.insertSource(source));try(var st=schema.createStatement()){st.execute("UPDATE paiflow_knowledge_repo SET owner_user_id=99");}session.clearCache();assertTrue(m.visibleRepositories(43,4).isEmpty(),"源owner变更不能继承旧授权");
   }
  }
 }
}
