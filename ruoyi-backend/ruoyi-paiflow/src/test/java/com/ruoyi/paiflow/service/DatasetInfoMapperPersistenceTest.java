package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.DatasetInfoRecord;
import com.ruoyi.paiflow.mapper.DatasetInfoMapper;
import java.nio.file.*;import java.time.LocalDateTime;import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;import org.apache.ibatis.mapping.Environment;import org.apache.ibatis.session.*;import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatasetInfoMapperPersistenceTest {
 @Test void realTablesKeepSourceTypesSeparateAndPersistPinnedRelationship()throws Exception{
  var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
  try(var connection=data.getConnection()){
  try(var statement=connection.createStatement()){
   statement.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.KnowledgeMapperPersistenceTest.utcNow'");
   String ddl=Files.readString(Path.of("sql/057-paiflow-dataset-info.sql")).replaceAll("(?m)^--.*$","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())statement.execute(part);
  }
  var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/DatasetInfoMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"DatasetInfoMapper.xml",config.getSqlFragments()).parse();}
  try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
   var mapper=session.getMapper(DatasetInfoMapper.class);var dataset=new DatasetInfoRecord();dataset.setSpaceId(42L);dataset.setOwnerUserId(7L);dataset.setName("Original personal");dataset.setDescription("description");dataset.setFileNum(3);dataset.setStatus(2);dataset.setLegacyIndex("old-user_5");dataset.setSourceInstance("source-A");dataset.setLegacyUid("old-user");dataset.setLegacyId(5L);dataset.setRevision(0L);dataset.setCreateTime(LocalDateTime.of(2025,1,1,0,0));dataset.setUpdateTime(LocalDateTime.of(2025,1,2,0,0));assertEquals(1,mapper.insert(dataset));assertNotNull(dataset.getId());assertEquals("old-user_5",mapper.lock(dataset.getId()).getLegacyIndex());assertEquals("source-A",mapper.find(dataset.getId()).getSourceInstance());assertEquals(0,mapper.list(42,8).size());
   for(String kind:List.of("DATASET_INFO","REPO")){var mapping=new LinkedHashMap<String,Object>();mapping.put("sourceInstance","source-A");mapping.put("legacyUid","old-user");mapping.put("sourceKind",kind);mapping.put("legacyId",5L);mapping.put("targetId",kind.equals("DATASET_INFO")?dataset.getId():900L);mapping.put("ownerUserId",7L);mapping.put("spaceId",42L);mapping.put("sourceHash","a".repeat(64));assertEquals(1,mapper.insertSource(mapping));}
   assertEquals(dataset.getId(),((Number)mapper.source("source-A","old-user","DATASET_INFO",5).get("targetId")).longValue());assertEquals(900L,((Number)mapper.source("source-A","old-user","REPO",5).get("targetId")).longValue());assertNull(mapper.source("source-B","old-user","REPO",5));
   var binding=new LinkedHashMap<String,Object>();binding.put("agentId",11L);binding.put("sourceKind","DATASET_INFO");binding.put("resourceId",dataset.getId());binding.put("resourceRevision",0L);binding.put("spaceId",42L);binding.put("ownerUserId",7L);binding.put("datasetIndexSnapshot","old-user_5");binding.put("bindingOrder",0);assertEquals(1,mapper.bind(binding));assertEquals(1,mapper.bindings(11).size());assertEquals("DATASET_INFO",mapper.bindings(11).get(0).get("sourceKind"));assertEquals(0L,((Number)mapper.bindings(11).get(0).get("resourceRevision")).longValue());assertTrue(mapper.bindings(12).isEmpty());assertEquals(1,mapper.clearBindings(11));assertTrue(mapper.bindings(11).isEmpty());
  }
  }
 }
}
