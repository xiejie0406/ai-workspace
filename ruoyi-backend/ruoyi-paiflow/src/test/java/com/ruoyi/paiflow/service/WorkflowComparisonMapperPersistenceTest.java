package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.WorkflowComparisonMapper;
import java.nio.file.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowComparisonMapperPersistenceTest {
 @Test void persistedComparisonKeepsOwnerSpaceAndPromptIdentityAndRetirementIsIdempotent()throws Exception{
  var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
  try(var schema=data.getConnection()){
   try(var ddl=schema.createStatement()){
    ddl.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.ShareMapperPersistenceTest.utcNow'");
    String sql=Files.readString(Path.of("sql/051-paiflow-workflow-comparison.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String statement:sql.split(";"))if(!statement.isBlank())ddl.execute(statement);
    ddl.execute("CREATE TABLE paiflow_prompt(id BIGINT PRIMARY KEY,prompt_key VARCHAR(64),space_id BIGINT,official INT,kind INT,deleted INT)");
    ddl.execute("INSERT INTO paiflow_prompt VALUES(15,'prompt-1',8,0,1,0),(16,'foreign',9,0,1,0),(17,'official',NULL,1,1,0)");
    ddl.execute("CREATE TABLE paiflow_workflow_version(workflow_id BIGINT,debug_owner_user_id BIGINT,debug_mode VARCHAR(16),debug_comparison_id VARCHAR(36))");
    ddl.execute("INSERT INTO paiflow_workflow_version VALUES(12,7,'comparison','12345678-1234-1234-1234-123456789abc')");
   }
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/WorkflowComparisonMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"WorkflowComparisonMapper.xml",config.getSqlFragments()).parse();}
   var factory=new SqlSessionFactoryBuilder().build(config);try(var session=factory.openSession(true)){
    var mapper=session.getMapper(WorkflowComparisonMapper.class);assertEquals(15L,((Number)mapper.prompt("prompt-1",8).get("id")).longValue());assertNotNull(mapper.prompt("15",8));assertNull(mapper.prompt("foreign",8));assertNotNull(mapper.prompt("official",8));
    var row=new LinkedHashMap<String,Object>();row.put("workflowId",12L);row.put("flowId","flow-1");row.put("spaceId",8L);row.put("ownerUserId",7L);row.put("promptId",15L);row.put("promptKey","prompt-1");row.put("type",1);row.put("data","{\"prompt\":\"原正文\"}");assertEquals(1,mapper.insert(row));
    assertEquals("{\"prompt\":\"原正文\"}",mapper.list(15,7,8).get(0).get("data"));assertTrue(mapper.list(15,9,8).isEmpty());assertTrue(mapper.list(15,7,9).isEmpty());assertEquals(0,mapper.clear(12,9,8));assertEquals(1,mapper.clear(12,7,8));
    String key="12345678-1234-1234-1234-123456789abc";assertEquals(1,mapper.debugCount(12,7,key));assertEquals(0,mapper.debugCount(12,9,key));assertEquals(0,mapper.retired(12,7,key));
    try(var other=factory.openSession(true)){other.getMapper(WorkflowComparisonMapper.class).retire(12,7,key);}
    assertEquals(1,mapper.retired(12,7,key));mapper.retire(12,7,key);assertEquals(1,mapper.retired(12,7,key));assertEquals(0,mapper.retired(12,9,key));assertEquals(1,mapper.debugCount(12,7,key));
   }
  }
 }
}
