package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ConversationStatisticsMapper;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public class ConversationAgentUsageMapperTest {
 /** H2仅补MySQL内置JSON_EXTRACT函数，执行的正式查询及JSON路径保持原样。 */
 public static String extract(String raw,String path){if(raw==null)return null;Object value=JSONPath.eval(JSON.parse(raw),path);return value==null?null:JSON.toJSONString(value,JSONWriter.Feature.WriteMapNullValue);}
 @Test void realRawModelUsageIsScopedToFormalParentAndChildAndMissingRemoteUsageStaysUnknown()throws Exception{
  var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");try(var schema=ds.getConnection()){
   try(var st=schema.createStatement()){
    st.execute("CREATE ALIAS JSON_EXTRACT FOR 'com.ruoyi.paiflow.service.ConversationAgentUsageMapperTest.extract'");
    st.execute("CREATE TABLE paiflow_conversation(id BIGINT,agent_id BIGINT,space_id BIGINT,owner_user_id BIGINT)");
    st.execute("CREATE TABLE paiflow_conversation_message(id BIGINT,chat_id BIGINT,space_id BIGINT,owner_user_id BIGINT,run_id VARCHAR,workflow_version_id BIGINT,create_time TIMESTAMP)");
    st.execute("CREATE TABLE paiflow_run(id VARCHAR,space_id BIGINT,owner_user_id BIGINT,workflow_version_id BIGINT,state VARCHAR)");
    st.execute("CREATE TABLE paiflow_subworkflow_operation(root_run_id VARCHAR,child_run_id VARCHAR)");
    st.execute("CREATE TABLE paiflow_agent_operation(id VARCHAR,run_id VARCHAR,space_id BIGINT,owner_user_id BIGINT,dispatch_started INT,state VARCHAR)");
    st.execute("CREATE TABLE paiflow_agent_step(step_id VARCHAR,operation_id VARCHAR,ordinal_no BIGINT,kind VARCHAR,state VARCHAR,failure_kind VARCHAR)");
    st.execute("CREATE TABLE paiflow_agent_step_frame(step_id VARCHAR,sequence_no BIGINT,raw_json CLOB)");
    st.execute("INSERT INTO paiflow_conversation VALUES(2,13,8,7)");
    st.execute("INSERT INTO paiflow_run VALUES('parent',8,7,12,'COMPLETED'),('child',8,7,14,'COMPLETED'),('debug',8,7,12,'COMPLETED'),('foreign',9,7,12,'COMPLETED')");
    st.execute("INSERT INTO paiflow_conversation_message VALUES(1,2,8,7,'parent',12,'2026-12-05 16:30:00')");
    st.execute("INSERT INTO paiflow_subworkflow_operation VALUES('parent','child')");
    st.execute("INSERT INTO paiflow_agent_operation VALUES('a1','parent',8,7,1,'COMPLETED'),('a2','child',8,7,1,'COMPLETED'),('a3','debug',8,7,1,'COMPLETED'),('a4','foreign',9,7,1,'COMPLETED')");
    st.execute("INSERT INTO paiflow_agent_step VALUES('s1','a1',0,'MODEL','COMPLETED',NULL),('s2','a2',0,'MODEL','COMPLETED',NULL),('s3','a3',0,'MODEL','COMPLETED',NULL),('s4','a4',0,'MODEL','COMPLETED',NULL)");
   }
   try(var insert=schema.prepareStatement("INSERT INTO paiflow_agent_step_frame VALUES(?,?,?)")){for(var row:List.of(List.of("s1",1,"{\"usage\":{\"total_tokens\":3}}"),List.of("s1",2,"{\"usage\":{\"total_tokens\":7}}"),List.of("s1",3,"{\"usage\":null}"),List.of("s2",1,"{\"header\":{\"status\":2},\"payload\":{\"usage\":{\"text\":{\"total_tokens\":11}}}}"),List.of("s3",1,"{\"usage\":{\"total_tokens\":999}}"),List.of("s4",1,"{\"usage\":{\"total_tokens\":999}}"))){insert.setString(1,(String)row.get(0));insert.setInt(2,(Integer)row.get(1));insert.setString(3,(String)row.get(2));insert.executeUpdate();}}
   var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),ds));try(var in=getClass().getResourceAsStream("/mapper/paiflow/ConversationStatisticsMapper.xml")){new XMLMapperBuilder(in,config,"ConversationStatisticsMapper.xml",config.getSqlFragments()).parse();}
   try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){var mapper=session.getMapper(ConversationStatisticsMapper.class);var facts=mapper.agentFacts(13,8,null);assertEquals(2,facts.size());var result=ConversationStatisticsService.aggregate(ConversationStatisticsService.normalizeAgentUsage(facts),false);assertEquals(18,result.getLongValue("totalTokens"));assertEquals(1,result.getIntValue("totalMessages"));assertTrue(result.getBooleanValue("tokenUsageComplete"));try(var st=schema.createStatement()){st.execute("INSERT INTO paiflow_agent_operation VALUES('remote','parent',8,7,1,'COMPLETED')");}session.clearCache();var incomplete=ConversationStatisticsService.aggregate(ConversationStatisticsService.normalizeAgentUsage(mapper.agentFacts(13,8,null)),false);assertNull(incomplete.get("totalTokens"));assertFalse(incomplete.getBooleanValue("tokenUsageComplete"));assertEquals(18,incomplete.getLongValue("reportedTokens"));assertTrue(mapper.agentFacts(13,9,null).isEmpty());}
  }
 }
}
