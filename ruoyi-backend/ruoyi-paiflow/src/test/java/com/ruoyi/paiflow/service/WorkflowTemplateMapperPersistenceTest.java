package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.CatalogRecord;
import com.ruoyi.paiflow.mapper.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WorkflowTemplateMapperPersistenceTest {
 @Test void actualMetadataAndPublicFixedLineageKeepSourceNamespacesOrderingAndWithdrawal()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");try(var schema=ds.getConnection()){
   try(var st=schema.createStatement()){
    st.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.CatalogMapperPersistenceTest.utcNow'");st.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");st.execute("CREATE TABLE paiflow_agent(id BIGINT PRIMARY KEY,deleted INT)");st.execute("CREATE TABLE paiflow_workflow_version(id BIGINT PRIMARY KEY)");st.execute("CREATE TABLE paiflow_application(id VARCHAR(36) PRIMARY KEY,state VARCHAR(16),deleted INT,workflow_version_id BIGINT,revision BIGINT)");st.execute("CREATE TABLE paiflow_publication_preparation(id VARCHAR(36) PRIMARY KEY,application_id VARCHAR(36),agent_id BIGINT,state VARCHAR(16),channel VARCHAR(16),application_revision BIGINT)");
    for(String file:List.of("036-paiflow-catalog.sql","073-paiflow-workflow-template.sql")){String ddl=Files.readString(Path.of("sql",file)).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())st.execute(part);}
    st.execute("INSERT INTO paiflow_space VALUES(3)");st.execute("INSERT INTO paiflow_agent VALUES(2,0)");st.execute("INSERT INTO paiflow_workflow_version VALUES(4)");st.execute("INSERT INTO paiflow_application VALUES('app','READY',0,4,0)");st.execute("INSERT INTO paiflow_publication_preparation VALUES('prepare','app',2,'PENDING','MARKET',0)");
   }
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));config.setMapUnderscoreToCamelCase(true);for(String name:List.of("CatalogMapper","WorkflowTemplateMapper"))try(var in=getClass().getResourceAsStream("/mapper/paiflow/"+name+".xml")){new XMLMapperBuilder(in,config,name,config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
    var catalog=session.getMapper(CatalogMapper.class);var m=session.getMapper(WorkflowTemplateMapper.class);var source=new CatalogRecord();source.setAgentId(2L);source.setSpaceId(3L);source.setOwnerUserId(42L);source.setWorkflowVersionId(4L);source.setPreparationId("prepare");source.setName("public source");source.setDescription("visible");source.setVersion(3);source.setBotType(10);source.setAllowCopy(true);assertEquals(1,catalog.insert(source));
    var group=base("origin",300);group.put("createUser","publisher");group.put("groupName","group");group.put("groupNameEn","group-en");group.put("sortIndex",1);group.put("isDelete",0);assertEquals(1,m.insertGroup(group));assertNotEquals(300L,((Number)group.get("id")).longValue());assertEquals("group-en",m.sourceGroup("origin",300).get("groupNameEn"));assertNull(m.sourceGroup("other-origin",300));assertEquals(1,m.groups().size());
    var one=template(400,group,source,10);var two=template(401,group,source,20);assertEquals(1,m.insertTemplate(one));assertEquals(1,m.insertTemplate(two));assertEquals("{\"name\":\"ability\"}",m.lock(((Number)one.get("id")).longValue()).get("coreAbilitiesJson"));var rows=m.list(7,null,0,50);assertEquals(2,rows.size());assertEquals(401L,((Number)rows.get(0).get("legacyId")).longValue());assertEquals(1,m.list(7,((Number)group.get("id")).longValue(),1,1).size());assertEquals(2,m.byMaas(77,null).size());assertTrue(m.byMaas(77,"other-origin").isEmpty());
    var invalid=template(402,group,source,30);invalid.put("catalogId",null);assertThrows(Exception.class,()->m.insertTemplate(invalid));
    try(var st=schema.createStatement()){st.execute("UPDATE paiflow_catalog SET visibility='PRIVATE'");}session.clearCache();assertTrue(m.list(42,null,0,50).isEmpty(),"即使源拥有者也不能把PRIVATE源当公开模板");
    try(var st=schema.createStatement()){st.execute("UPDATE paiflow_catalog SET visibility='PUBLIC',revision=1");}session.clearCache();assertTrue(m.list(7,null,0,50).isEmpty(),"固定旧revision不能自动追随新公开源");
    try(var st=schema.createStatement()){st.execute("UPDATE paiflow_catalog SET revision=0");st.execute("UPDATE paiflow_application SET revision=1");}session.clearCache();assertTrue(m.list(7,null,0,50).isEmpty(),"实际发布准备失效后不能继续列模板");
   }
  }
 }
 private static Map<String,Object> base(String instance,long legacy){var row=new LinkedHashMap<String,Object>();row.put("sourceInstance",instance);row.put("legacyId",legacy);row.put("createTime",LocalDateTime.of(2020,1,2,3,4));row.put("updateTime",LocalDateTime.of(2020,1,2,3,4));row.put("sourceHash","a".repeat(64));row.put("importedBy",42L);return row;}
 private static Map<String,Object> template(long legacy,Map<String,Object> group,CatalogRecord catalog,int order){var row=base("origin",legacy);row.put("legacyMaasId",77L);row.put("legacyBotId",999);row.put("legacyGroupId",300L);row.put("groupId",group.get("id"));row.put("coreAbilitiesJson","{\"name\":\"ability\"}");row.put("coreScenariosJson","{\"name\":\"scenario\"}");row.put("isAct",1);row.put("title","template");row.put("orderIndex",order);row.put("catalogId",catalog.getId());row.put("workflowVersionId",4L);row.put("catalogRevision",0L);return row;}
}
