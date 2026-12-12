package com.ruoyi.paiflow.service;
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
class AgentStepMapperPersistenceTest {
 @Test void actualUniqueStepAndRawFramesLateReceiptAndStopConstraints()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
  try(var ddl=ds.getConnection()){
   String sql=Files.readString(Path.of("sql/067-paiflow-agent-step.sql")).replaceAll("(?m)^--.*$","");
   try(var st=ddl.createStatement()){for(String part:sql.split(";"))if(!part.isBlank())st.execute(part);st.execute("CREATE TABLE paiflow_agent_operation(id VARCHAR,run_id VARCHAR,profile_json LONGTEXT)");st.execute("CREATE TABLE paiflow_model_operation(run_id VARCHAR,resource_id VARCHAR,parameters_json LONGTEXT)");st.execute("CREATE TABLE paiflow_run(id VARCHAR,engine_profile VARCHAR)");st.execute("INSERT INTO paiflow_run VALUES('run','python')");st.execute("INSERT INTO paiflow_agent_operation VALUES('operation','run','{}')");st.execute("INSERT INTO paiflow_model_operation VALUES('run','model','{}')");}
   try(var alter=ddl.createStatement()){alter.execute("ALTER TABLE paiflow_model_operation ADD COLUMN approval_json LONGTEXT");}
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));
   try(var in=getClass().getResourceAsStream("/mapper/paiflow/AgentStepMapper.xml")){new XMLMapperBuilder(in,config,"AgentStepMapper.xml",config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
    var m=session.getMapper(AgentStepMapper.class);var row=new HashMap<String,Object>();row.put("stepId","step");row.put("operationId","operation");row.put("ordinal",0);row.put("kind","MODEL");row.put("resourceId","model");row.put("requestJson","{}");row.put("requestHash","a".repeat(64));row.put("snapshotHash","b".repeat(64));row.put("transcriptHash","c".repeat(64));assertEquals(1,m.insert(row));assertEquals("step",m.list("operation").get(0).get("stepId"));assertEquals("{}",m.find("step").get("requestJson"));assertThrows(Exception.class,()->m.insert(row));assertEquals(1,m.frame("step",1,"{\"choices\":[]}","d".repeat(64)));assertEquals("{\"choices\":[]}",m.frames("step").get(0).get("rawJson"));assertThrows(Exception.class,()->m.frame("step",1,"{}","e".repeat(64)));assertEquals(1,m.unknown("step","PROVIDER_UNCERTAIN"));assertEquals(1,m.complete("step","{\"frames\":[]}","real:"+"f".repeat(64)));assertEquals("COMPLETED",m.find("step").get("state"));assertEquals(0,m.unknown("step","PROVIDER_UNCERTAIN"));assertEquals(2,m.modelCalls("run","model"));assertEquals(2,m.modelReservations("run","model").size());assertTrue(m.modelReservations("run","model").stream().anyMatch(value->"{}".equals(value.get("parametersJson"))));
   }
  }
 }
}
