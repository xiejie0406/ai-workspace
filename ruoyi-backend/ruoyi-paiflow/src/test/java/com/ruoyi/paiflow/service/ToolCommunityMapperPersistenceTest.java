package com.ruoyi.paiflow.service;

import com.ruoyi.paiflow.mapper.*;
import java.nio.file.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ToolCommunityMapperPersistenceTest {
    @Test void actualSqlPreservesFavoriteRetryAndUserNamespaceIsolationAndFeedbackScope() throws Exception {
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try(var schema=data.getConnection()){
            try(var ddl=schema.createStatement()){
                ddl.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.ShareMapperPersistenceTest.utcNow'");
                String sql=Files.readString(Path.of("sql/046-paiflow-tool-community.sql")).replaceAll("(?m)^--.*$","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");
                for(String statement:sql.split(";"))if(!statement.isBlank())ddl.execute(statement);
            }
            var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));
            for(String name:List.of("ToolCommunityMapper","WorkflowFeedbackMapper"))try(var input=getClass().getResourceAsStream("/mapper/paiflow/"+name+".xml")){assertNotNull(input);new XMLMapperBuilder(input,config,name+".xml",config.getSqlFragments()).parse();}
            try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)){
                var mapper=session.getMapper(ToolCommunityMapper.class);
                mapper.favorite(7,"HTTP","same");mapper.favorite(7,"HTTP","same");mapper.favorite(7,"MCP","same");mapper.favorite(9,"HTTP","same");
                assertEquals(2,mapper.favorites(7).size());assertEquals(1,mapper.favorites(9).size());
                try(var query=schema.createStatement();var result=query.executeQuery("SELECT favorite_events FROM paiflow_tool_favorite WHERE user_id=7 AND resource_kind='HTTP'")){assertTrue(result.next());assertEquals(1,result.getInt(1));}
                assertEquals(1,mapper.unfavorite(7,"HTTP","same"));assertEquals(1,mapper.favorites(7).size());mapper.favorite(7,"HTTP","same");
                try(var query=schema.createStatement();var result=query.executeQuery("SELECT favorite_events FROM paiflow_tool_favorite WHERE user_id=7 AND resource_kind='HTTP'")){assertTrue(result.next());assertEquals(2,result.getInt(1));}
                assertEquals(1,mapper.publish(12,13,7,8,"Original"));assertEquals(0,mapper.updatePublication(12,14,7,1,"WITHDRAWN","Changed"));assertEquals(1,mapper.updatePublication(12,14,7,0,"WITHDRAWN","Changed"));assertEquals("WITHDRAWN",mapper.publication(12).get("state"));
                var feedback=session.getMapper(WorkflowFeedbackMapper.class);var row=new LinkedHashMap<String,Object>();
                row.put("sid","run-1");row.put("workflowId",12L);row.put("flowId","flow-1");row.put("agentId",13L);row.put("spaceId",8L);row.put("ownerUserId",7L);row.put("userName","用户");row.put("description","真实失败反馈");row.put("picUrl","");row.put("status","FAILED");row.put("startTime",null);row.put("endTime",null);row.put("costTime",null);row.put("errorCode","1003");assertEquals(1,feedback.insert(row));
                assertEquals("run-1",feedback.list(12,7,8).get(0).get("sid"));assertTrue(feedback.list(12,9,8).isEmpty());assertTrue(feedback.list(12,7,9).isEmpty());
            }
        }
    }
}
