package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ModelMetadataMapper;
import com.ruoyi.paiflow.domain.ModelRecord;
import java.util.*;
import java.nio.file.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ModelMetadataPersistenceTest {
 @Test void actualVersionRelationshipsDeduplicateCustomNamesAndKeepOldVersionsAndSourceNamespaces()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");try(var schema=ds.getConnection()){
   try(var st=schema.createStatement()){st.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.CatalogMapperPersistenceTest.utcNow'");st.execute("CREATE TABLE paiflow_model(id BIGINT PRIMARY KEY,space_id BIGINT,latest_version_id BIGINT,revision BIGINT,deleted INT)");st.execute("INSERT INTO paiflow_model VALUES(17,3,40,0,0)");String ddl=Files.readString(Path.of("sql/075-paiflow-model-metadata.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())st.execute(part);}
   var c=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));try(var in=getClass().getResourceAsStream("/mapper/paiflow/ModelMetadataMapper.xml")){new XMLMapperBuilder(in,c,"ModelMetadataMapper",c.getSqlFragments()).parse();}try(var session=new SqlSessionFactoryBuilder().build(c).openSession(true)){var mapper=session.getMapper(ModelMetadataMapper.class);var service=new ModelCategoryBindings(mapper);var official=new LinkedHashMap<Long,JSONObject>();official.put(100L,JSONObject.of("id",100,"pid",0,"key","modelCategory","name","category","sortOrder",0));official.put(101L,JSONObject.of("id",101,"pid",100,"key","modelCategory","name","other","sortOrder",1));official.put(102L,JSONObject.of("id",102,"pid",101,"key","modelCategory","name","official-match","sortOrder",1));var model=new ModelRecord();model.setId(17L);model.setSpaceId(3L);model.setOwnerUserId(42L);model.setConfigurationJson(JSONObject.of("modelCategoryReq",JSONObject.of("categoryCustom",JSONObject.of("pid",101,"customName","  user category  "))).toJSONString());service.freeze(model,40,official);var first=mapper.bindings(40,3);assertEquals(1,first.size());assertEquals("CUSTOM",first.get(0).get("source"));long custom=((Number)first.get(0).get("id")).longValue();model.setLatestVersionId(40L);assertTrue(JSON.toJSONString(service.project(model,official)).contains("user category"));service.freeze(model,41,official);assertEquals(custom,((Number)mapper.bindings(41,3).get(0).get("id")).longValue());model.setOwnerUserId(43L);service.freeze(model,42,official);assertNotEquals(custom,((Number)mapper.bindings(42,3).get(0).get("id")).longValue());model.setConfigurationJson(JSONObject.of("modelCategoryReq",JSONObject.of("categoryCustom",JSONObject.of("pid",101,"customName","official-match"))).toJSONString());service.freeze(model,43,official);assertEquals("SYSTEM",mapper.bindings(43,3).get(0).get("source"));assertEquals("CUSTOM",mapper.bindings(40,3).get(0).get("source"));assertThrows(Exception.class,()->mapper.bind(40,17,3,"modelCategory","CUSTOM",custom));assertTrue(mapper.bindings(40,4).isEmpty());
    var row=new HashMap<String,Object>();row.put("sourceInstance","original");row.put("legacyId",17);row.put("sourceJson","{\"name\":\"official\"}");row.put("sourceHash","a".repeat(64));row.put("modelId",17);row.put("modelVersionId",40);row.put("modelRevision",0);row.put("spaceId",3);row.put("importedBy",42);assertEquals(1,mapper.insertCommon(row));assertNotEquals(17L,((Number)row.get("id")).longValue());assertNull(mapper.commonSource("another",17));assertEquals(1,mapper.commons(3,42,null).size());assertEquals("{\"name\":\"official\"}",mapper.common(((Number)row.get("id")).longValue()).get("sourceJson"));row.remove("id");row.put("sourceInstance","another");row.put("mappedOwnerUserId",99);assertEquals(1,mapper.insertCommon(row));assertEquals(1,mapper.commons(3,42,null).size());assertEquals(2,mapper.commons(3,99,null).size());try(var st=schema.createStatement()){st.execute("UPDATE paiflow_model SET revision=1");}session.clearCache();assertTrue(mapper.commons(3,42,null).isEmpty());
   }
  }
 }
}
