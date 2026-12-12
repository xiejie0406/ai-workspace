package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AgentPublicationProjectionTest {
    @Test void listFiltersActualMarketStatusAndKeepsApiPublicationSeparate() {
        var mapper=mock(AgentMapper.class);var projection=mock(AgentPublicationMapper.class);var access=mock(ResourceAccessService.class);
        var service=new AgentService(mapper,access,mock(IdentityMappingService.class),mock(WorkflowService.class));service.usePublications(projection);
        when(projection.states(3,null)).thenReturn(List.of(Map.of("agentId",1L,"marketActive",true),Map.of("agentId",2L,"apiActive",true),Map.of("agentId",3L,"marketWithdrawn",true)));
        when(mapper.listWithIds(anyLong(),any(),any(),any(),anyLong(),anyInt(),anyList(),anyBoolean())).thenReturn(List.of());
        service.list(3,JSONObject.of("botStatus",List.of(2)));verify(mapper).countWithIds(3,null,null,List.of(1L),false);
        service.list(3,JSONObject.of("botStatus",List.of(-9)));verify(mapper).countWithIds(3,null,null,List.of(1L,3L),true);
        service.list(3,JSONObject.of("botStatus",List.of(0)));verify(mapper).countWithIds(3,null,null,List.of(3L),false);
    }
    @Test void mapperUsesEffectiveApplicationRevisionAndSpaceForEachChannel() throws Exception {
        var data=new JdbcDataSource();data.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try(var connection=data.getConnection();var sql=connection.createStatement()) {
            sql.execute("CREATE TABLE paiflow_agent(id BIGINT,space_id BIGINT,deleted INT)");
            sql.execute("CREATE TABLE paiflow_application(id VARCHAR(36),space_id BIGINT,workflow_version_id BIGINT,revision BIGINT,state VARCHAR(20),deleted INT)");
            sql.execute("CREATE TABLE paiflow_publication_preparation(id VARCHAR(36),application_id VARCHAR(36),application_revision BIGINT,agent_id BIGINT,space_id BIGINT,state VARCHAR(20),channel VARCHAR(20))");
            sql.execute("CREATE TABLE paiflow_catalog(agent_id BIGINT,space_id BIGINT,preparation_id VARCHAR(36),workflow_version_id BIGINT,state VARCHAR(20))");
            sql.execute("CREATE TABLE paiflow_api_publication(application_id VARCHAR(36),preparation_id VARCHAR(36),workflow_version_id BIGINT,application_revision BIGINT,state VARCHAR(20))");
            sql.execute("INSERT INTO paiflow_agent VALUES(1,3,0),(2,4,0)");sql.execute("INSERT INTO paiflow_application VALUES('app',3,9,2,'READY',0)");
            sql.execute("INSERT INTO paiflow_publication_preparation VALUES('market','app',2,1,3,'PENDING','MARKET'),('api','app',2,1,3,'PENDING','API')");
            sql.execute("INSERT INTO paiflow_catalog VALUES(1,3,'market',9,'ACTIVE')");sql.execute("INSERT INTO paiflow_api_publication VALUES('app','api',9,2,'ACTIVE')");
        }
        var config=new Configuration(new Environment("test",new JdbcTransactionFactory(),data));
        try(var xml=getClass().getResourceAsStream("/mapper/paiflow/AgentPublicationMapper.xml")) {new XMLMapperBuilder(xml,config,"projection",config.getSqlFragments()).parse();}
        try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)) {
            var mapper=session.getMapper(AgentPublicationMapper.class);var state=mapper.states(3,1L).get(0);assertEquals(Boolean.TRUE,state.get("marketActive"));assertEquals(Boolean.TRUE,state.get("apiActive"));assertTrue(mapper.states(4,1L).isEmpty());
            try(var connection=data.getConnection();var sql=connection.createStatement()){sql.execute("UPDATE paiflow_application SET revision=3");}
            session.clearCache();state=mapper.states(3,1L).get(0);assertEquals(Boolean.FALSE,state.get("marketActive"));assertEquals(Boolean.FALSE,state.get("apiActive"));
        }
    }
}
