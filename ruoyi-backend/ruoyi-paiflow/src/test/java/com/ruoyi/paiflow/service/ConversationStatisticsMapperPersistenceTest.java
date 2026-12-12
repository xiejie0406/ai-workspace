package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.mapper.ConversationStatisticsMapper;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ConversationStatisticsMapperPersistenceTest {
 @Test void actualQueryIncludesChildUsageAndExcludesDebugRunsForeignSpaceAndMismatchedMessageOwner()throws Exception{
  var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
  try(var schema=data.getConnection()){
   try(var ddl=schema.createStatement()){
    ddl.execute("CREATE TABLE paiflow_conversation(id BIGINT,agent_id BIGINT,space_id BIGINT,owner_user_id BIGINT)");
    ddl.execute("CREATE TABLE paiflow_conversation_message(id BIGINT,chat_id BIGINT,space_id BIGINT,owner_user_id BIGINT,run_id VARCHAR(64),workflow_version_id BIGINT,create_time TIMESTAMP)");
    ddl.execute("CREATE TABLE paiflow_run(id VARCHAR(64),space_id BIGINT,owner_user_id BIGINT,workflow_version_id BIGINT,state VARCHAR(32))");
    ddl.execute("CREATE TABLE paiflow_model_operation(id VARCHAR(64),run_id VARCHAR(64),space_id BIGINT,owner_user_id BIGINT,workflow_version_id BIGINT,dispatch_started INT,state VARCHAR(32),usage_json VARCHAR(1000))");
    ddl.execute("CREATE TABLE paiflow_subworkflow_operation(root_run_id VARCHAR(64),child_run_id VARCHAR(64))");
    ddl.execute("INSERT INTO paiflow_conversation VALUES(2,13,8,7),(9,13,9,7)");
    ddl.execute("INSERT INTO paiflow_run VALUES('parent',8,7,12,'COMPLETED'),('child',8,7,14,'COMPLETED'),('debug',8,7,12,'COMPLETED'),('foreign',9,7,12,'COMPLETED')");
    ddl.execute("INSERT INTO paiflow_conversation_message VALUES(1,2,8,7,'parent',12,'2026-12-05 16:30:00'),(2,9,9,7,'foreign',12,'2026-12-05 16:30:00'),(3,2,8,99,'parent',12,'2026-12-05 16:30:00')");
    ddl.execute("INSERT INTO paiflow_subworkflow_operation VALUES('parent','child')");
    ddl.execute("INSERT INTO paiflow_model_operation VALUES('model-1','parent',8,7,12,1,'COMPLETED','{\"total_tokens\":7}'),('model-2','child',8,7,14,1,'COMPLETED','{\"total_tokens\":9}'),('debug-op','debug',8,7,12,1,'COMPLETED','{\"total_tokens\":999}')");
   }
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));try(var input=getClass().getResourceAsStream("/mapper/paiflow/ConversationStatisticsMapper.xml")){assertNotNull(input);new XMLMapperBuilder(input,config,"ConversationStatisticsMapper.xml",config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
    var mapper=session.getMapper(ConversationStatisticsMapper.class);var facts=mapper.facts(13,8,null);assertEquals(2,facts.size());var result=ConversationStatisticsService.aggregate(facts,false);assertEquals(1,result.getIntValue("totalMessages"));assertEquals(16,result.getLongValue("totalTokens"));assertTrue(mapper.facts(99,8,null).isEmpty());
   }
  }
 }
}
