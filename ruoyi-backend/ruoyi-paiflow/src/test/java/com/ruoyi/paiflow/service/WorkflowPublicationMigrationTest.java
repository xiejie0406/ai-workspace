package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowScopeFacade;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class WorkflowPublicationMigrationTest {
    public static Timestamp utcNow(){return Timestamp.from(Instant.now());}
    @Test void actualPublishedVersionWinsOverNewerDraftAndDraftInvalidationDoesNotOfflineChannel()throws Exception {
        var db=new JdbcDataSource();db.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try(var schema=db.getConnection();var sql=schema.createStatement()) {
            sql.execute("CREATE ALIAS UTC_TIMESTAMP FOR 'com.ruoyi.paiflow.service.WorkflowPublicationMigrationTest.utcNow'");sql.execute("CREATE TABLE paiflow_space(id BIGINT PRIMARY KEY)");sql.execute("CREATE TABLE paiflow_workflow(id BIGINT PRIMARY KEY)");
            sql.execute("CREATE TABLE paiflow_workflow_version(id BIGINT PRIMARY KEY,workflow_id BIGINT,space_id BIGINT,name VARCHAR(64),version_num VARCHAR(64),create_time TIMESTAMP,debug_mode VARCHAR(64))");
            sql.execute("CREATE TABLE paiflow_application(id VARCHAR(36),workflow_id BIGINT,space_id BIGINT,workflow_version_id BIGINT,revision BIGINT,state VARCHAR(20),deleted INT)");
            sql.execute("CREATE TABLE paiflow_publication_preparation(id VARCHAR(36) PRIMARY KEY,workflow_id BIGINT,space_id BIGINT,application_id VARCHAR(36),application_revision BIGINT,state VARCHAR(20),channel VARCHAR(20))");
            sql.execute("CREATE TABLE paiflow_api_publication(application_id VARCHAR(36),preparation_id VARCHAR(36),workflow_version_id BIGINT,application_revision BIGINT,state VARCHAR(20))");
            sql.execute("CREATE TABLE paiflow_catalog(space_id BIGINT,preparation_id VARCHAR(36),workflow_version_id BIGINT,state VARCHAR(20))");
            String ddl=Files.readString(Path.of("sql/054-paiflow-publication-invalidation.sql")).replaceAll("(?m)^--.*$","").replace(" CHARACTER SET ascii COLLATE ascii_bin","").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4","");for(String part:ddl.split(";"))if(!part.isBlank())sql.execute(part);
            sql.execute("INSERT INTO paiflow_space VALUES(3)");sql.execute("INSERT INTO paiflow_workflow VALUES(9)");sql.execute("INSERT INTO paiflow_workflow_version VALUES(5,9,3,'Published','1','2026-01-01',NULL),(6,9,3,'New draft','2','2026-02-01',NULL)");sql.execute("INSERT INTO paiflow_application VALUES('app',9,3,5,2,'READY',0)");sql.execute("INSERT INTO paiflow_publication_preparation VALUES('p',9,3,'app',2,'PENDING','API')");sql.execute("INSERT INTO paiflow_api_publication VALUES('app','p',5,2,'ACTIVE')");
            var config=new Configuration(new Environment("isolated",new JdbcTransactionFactory(),db));try(var xml=getClass().getResourceAsStream("/mapper/paiflow/WorkflowPublicationMapper.xml")){new XMLMapperBuilder(xml,config,"publication",config.getSqlFragments()).parse();}
            try(var session=new SqlSessionFactoryBuilder().build(config).openSession(true)) {
                var mapper=session.getMapper(WorkflowPublicationMapper.class);assertEquals(5L,((Number)mapper.published(9,3).get(0).get("versionId")).longValue());assertTrue(mapper.published(9,4).isEmpty());
                mapper.invalidate(42,9,3,"p",7);session.clearCache();var p=new PublicationPreparationRecord();p.setOwnerUserId(42L);p.setId("p");assertEquals(409,assertThrows(ServiceException.class,()->new PublicationInvalidationGuard(mapper).requireCurrent(p)).getCode());
                assertEquals(1,mapper.published(9,3).size());assertEquals(0,mapper.invalidated(43,"p"));
                sql.execute("UPDATE paiflow_application SET revision=3");session.clearCache();assertTrue(mapper.published(9,3).isEmpty());
            }
        }
    }
    @Test void maximumUsesRealPublishedFixedVersionAndOriginalIoConversion() {
        var flow=new WorkflowRecord();flow.setId(9L);flow.setSpaceId(3L);var versions=mock(WorkflowMapper.class);var workflows=mock(WorkflowService.class);var legacy=mock(LegacyWorkflowScopeFacade.class);var mapper=mock(WorkflowPublicationMapper.class);
        when(versions.findByFlowId("flow")).thenReturn(flow);when(workflows.require(9,3L,"paiflow:workflow:query",3,false)).thenReturn(flow);when(mapper.published(9,3)).thenReturn(List.of(Map.of("versionId",5L,"name","Published","versionNum","1","publishChannel",3)));
        var canvas=JSONObject.of("nodes",new JSONArray(List.of(JSONObject.of("id","node-start::s","data",JSONObject.of("outputs",new JSONArray(List.of(JSONObject.of("name","question","required",true,"schema",JSONObject.of("type","string")))))),JSONObject.of("id","node-end::e","data",JSONObject.of("nodeParam",JSONObject.of("outputMode",1))))));when(workflows.versionDetail(5)).thenReturn(JSONObject.of("data",canvas.toJSONString()));
        var service=new WorkflowPublicationService(workflows,legacy,versions,mapper,mock(PublicationPreparationMapper.class),mock(PublicationManagementService.class),mock(ResourceAccessService.class),mock(AgentService.class));var result=service.maximum("flow","3");assertEquals("Published",result.get("version"));assertEquals("question",result.getJSONObject("ioInversion").getJSONArray("inputs").getJSONObject(0).get("name"));assertEquals(List.of("content","reasoning_content"),result.getJSONObject("ioInversion").getJSONArray("outputs").stream().map(v->((JSONObject)v).getString("name")).toList());verify(versions,never()).latestVersion(9);verify(legacy).detail(9,"3",null);
    }
    @Test void readySetterCannotManufactureTrueWithoutCurrentReadiness() {
        var ready=mock(PublicationManagementService.class);var mapper=mock(WorkflowPublicationMapper.class);var service=new WorkflowPublicationService(mock(WorkflowService.class),mock(LegacyWorkflowScopeFacade.class),mock(WorkflowMapper.class),mapper,mock(PublicationPreparationMapper.class),ready,mock(ResourceAccessService.class),mock(AgentService.class));assertFalse(service.canPublish(9,"3"));verify(ready).canPublishWorkflow(9,"3");verifyNoInteractions(mapper);
    }
}
