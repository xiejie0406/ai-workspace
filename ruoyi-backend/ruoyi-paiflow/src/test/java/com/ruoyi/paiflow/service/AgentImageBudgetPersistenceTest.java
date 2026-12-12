package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.AgentStepMapper;
import java.nio.file.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AgentImageBudgetPersistenceTest {
 @Test void ordinaryImageBeforeAgentReservesActualBase64BytesExactlyOnceAcrossRealLedgerQuery()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");try(var schema=ds.getConnection()){
   try(var st=schema.createStatement()){String ddl=Files.readString(Path.of("sql/067-paiflow-agent-step.sql")).replaceAll("(?m)^--.*$","");for(String part:ddl.split(";"))if(!part.isBlank())st.execute(part);st.execute("CREATE TABLE paiflow_run(id VARCHAR,engine_profile VARCHAR)");st.execute("CREATE TABLE paiflow_model_operation(run_id VARCHAR,resource_id VARCHAR,parameters_json LONGTEXT)");st.execute("CREATE TABLE paiflow_agent_operation(id VARCHAR,run_id VARCHAR,profile_json LONGTEXT)");st.execute("INSERT INTO paiflow_run VALUES('run','python')");}
   String id="11111111-1111-1111-1111-111111111111";var options=JSONObject.of("temperature",1.0,"maxTokens",32,"topK",3,"patchId",new JSONArray(),"respFormat",0,"searchDisable",true,"extraParams",new JSONObject());var parameters=JSONObject.of("provider","xinghuo","modelName","image","mode","chat","messages",JSONArray.of(JSONObject.of("role","user","content","paiflow-file:"+id,"content_type","image"),JSONObject.of("role","user","content","question")),"options",options);
   try(var alter=schema.createStatement()){alter.execute("ALTER TABLE paiflow_model_operation ADD COLUMN approval_json LONGTEXT");}
   try(var insert=schema.prepareStatement("INSERT INTO paiflow_model_operation(run_id,resource_id,parameters_json) VALUES('run','model',?)")){insert.setString(1,parameters.toJSONString());insert.executeUpdate();}
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));try(var in=getClass().getResourceAsStream("/mapper/paiflow/AgentStepMapper.xml")){new XMLMapperBuilder(in,config,"AgentStepMapper.xml",config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){var mapper=session.getMapper(AgentStepMapper.class);var budget=new AgentStepModelBudget(mapper);long opaque=budget.reserved("run","model","xinghuo",null);var resources=JSONObject.of("attachmentFiles",JSONObject.of(id,JSONObject.of("bytes",3000)));long agent=budget.reserved("run","model","xinghuo",null,resources);assertEquals(opaque+4000,agent);assertEquals(opaque+ModelImageSources.reservedBytes(parameters,resources),agent);assertTrue(opaque<4000&&agent>4000,"仅opaque本会错误放行4000预算，Agent必须包含实际图片");assertThrows(RuntimeException.class,()->budget.reserved("run","model","xinghuo",null,new JSONObject()));assertEquals(1,mapper.modelCalls("run","model"));
    var snapshot=JSONObject.of("nodeId","spark-llm::image","reference","paiflow-file:"+id,"file",JSONObject.of("fileRef","paiflow-file:"+id,"bytes",3000));try(var update=schema.prepareStatement("UPDATE paiflow_model_operation SET approval_json=?")){update.setString(1,JSONObject.of("candidate",JSONObject.of("imageSourcesJson",RunJsonBoundary.canonicalFull(snapshot))).toJSONString());update.executeUpdate();}session.clearCache();assertEquals(agent,budget.reserved("run","model","xinghuo",null,new JSONObject()),"动态图片必须从同一真实013候选快照计入Agent预算");
   }
  }
 }
}
