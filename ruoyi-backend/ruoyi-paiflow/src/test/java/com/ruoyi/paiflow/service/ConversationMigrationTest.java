package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.AgentRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConversationMigrationTest {
    @Test void titleKeepsOriginalSixteenCharacterRuleAndDefaults(){
        assertEquals("New Chat Window",ConversationService.title(null,"New Chat Window"));
        assertEquals("1234567890123456",ConversationService.title("1234567890123456789","ignored"));
        assertThrows(ServiceException.class,()->ConversationService.title("bad\u0000title","ignored"));
        for(Object value:List.of(0,-1,"1.0","1 OR 1=1",true))assertThrows(ServiceException.class,()->ConversationService.positive(value));
    }
    @Test void createReusesExistingRootAndRestoresDeletedTreeInsteadOfInventingNewRun(){
        var f=new Fixture();var row=row();row.put("deleted",1);when(f.mapper.latestRoot(42,7,3)).thenReturn(row);when(f.mapper.find(11)).thenReturn(row());
        var result=f.service.create("42",JSONObject.of("botId",3));assertEquals(11L,result.getLong("id"));assertTrue(result.getBooleanValue("isOldBlankList"));
        assertEquals("ruoyi:7",result.get("uid"));
        verify(f.mapper).restore(11,7);verify(f.mapper,never()).insert(any());verifyNoInteractions(f.applications,f.runs);
    }
    @Test void emptyLatestBranchIsReusedAndRunBackedBranchCreatesChild(){
        var f=new Fixture();when(f.mapper.lock(11)).thenReturn(row());when(f.mapper.latestBranch(11,7)).thenReturn(row());
        assertEquals(11L,f.service.restart("42",11).getLong("id"));verify(f.mapper,never()).insert(any());
        when(f.mapper.countRuns(11,7)).thenReturn(1L);var child=new AtomicReference<Map<String,Object>>();
        when(f.mapper.insert(any())).thenAnswer(i->{Map<String,Object> value=i.getArgument(0);value.put("id",12L);child.set(new LinkedHashMap<>(value));return 1;});
        when(f.mapper.find(12)).thenAnswer(i->{var value=child.get();value.put("enabled",1);value.put("deleted",0);return value;});
        var created=f.service.restart("42",11);assertEquals(12L,created.getLong("id"));assertEquals(11L,created.getLong("rootChatId"));assertEquals(11L,created.getLong("parentChatId"));
    }
    @Test void otherUserAndOtherSpaceCannotReadOrDeleteChat(){
        var f=new Fixture();var other=row();other.put("ownerUserId",8L);when(f.mapper.lock(11)).thenReturn(other);assertThrows(ServiceException.class,()->f.service.delete("42",11));verify(f.mapper,never()).deleteTree(anyLong(),anyLong());
        var otherSpace=row();otherSpace.put("spaceId",99L);when(f.mapper.find(11)).thenReturn(otherSpace);assertThrows(ServiceException.class,()->f.service.detail("42",11));
    }
    @Test void applicationRunIsLinkedOnceAndSameKeyCannotChangeInput(){
        var f=new Fixture();when(f.mapper.lock(11)).thenReturn(row());when(f.applications.detail("app-one")).thenReturn(JSONObject.of("botId",3,"spaceId",42,"state","READY"));
        var run=new RunService.View("run-one",55,"QUEUED",1,0,0,"2030-01-01T00:00:00Z",null);
        when(f.applications.invoke(eq("app-one"),eq(2L),any(),anyString(),eq(300))).thenReturn(run);when(f.runs.detail("run-one")).thenReturn(run);
        var saved=new AtomicReference<Map<String,Object>>();when(f.mapper.request(11,"request-one")).thenAnswer(i->saved.get());
        when(f.mapper.link(any())).thenAnswer(i->{Map<String,Object> value=i.getArgument(0);saved.set(new LinkedHashMap<>(value));return 1;});when(f.mapper.touch(11)).thenReturn(1);
        var body=JSONObject.of("applicationRevision",2,"input",JSONObject.of("question","hello"));
        assertEquals("run-one",f.service.invoke("42",11,"app-one","request-one",body).runId());
        assertEquals("run-one",f.service.invoke("42",11,"app-one","request-one",body).runId());verify(f.applications,times(1)).invoke(eq("app-one"),eq(2L),any(),anyString(),eq(300));
        body.getJSONObject("input").put("question","changed");assertThrows(ServiceException.class,()->f.service.invoke("42",11,"app-one","request-one",body));
    }
    @Test void mismatchedApplicationCannotCreateRun(){
        var f=new Fixture();when(f.mapper.lock(11)).thenReturn(row());when(f.applications.detail("app-other")).thenReturn(JSONObject.of("botId",4,"spaceId",42,"state","READY"));
        assertThrows(ServiceException.class,()->f.service.invoke("42",11,"app-other","request-one",JSONObject.of("applicationRevision",2,"input",new JSONObject())));
        verify(f.applications,never()).invoke(anyString(),any(),any(),anyString(),anyInt());verify(f.mapper,never()).link(any());
    }
    @Test void botInfoReturnsOnlyUniqueExactApplicationReadBinding(){
        var f=new Fixture();when(f.mapper.latestRoot(42,7,3)).thenReturn(row());when(f.mapper.latestBranch(11,7)).thenReturn(row());var app=JSONObject.of("id","app-one","botId",3,"spaceId",42,"state","READY","revision",2,"workflowVersionId",55);
        when(f.applications.legacyList("42")).thenReturn(List.of(app));var result=f.service.botInfo("42",3,"undefined");assertEquals("app-one",result.get("applicationId"));assertEquals(55,result.getIntValue("workflowVersionId"));
        when(f.applications.legacyList("42")).thenReturn(List.of(app,JSONObject.of("id","app-two","botId",3,"spaceId",42,"state","READY","revision",3,"workflowVersionId",56)));
        var ambiguous=f.service.botInfo("42",3,null);assertEquals("selection_required",ambiguous.get("applicationBindingStatus"));assertFalse(ambiguous.containsKey("applicationId"));
        assertEquals("unconfigured",f.service.botInfo("42",3,"unknown-old-version").get("applicationBindingStatus"));
    }
    @Test void botInfoRestoresSameCentreLatestBranchAndRejectsForeignBranch(){
        var f=new Fixture();when(f.mapper.latestRoot(42,7,3)).thenReturn(row());var branch=row();branch.put("id",12L);when(f.mapper.latestBranch(11,7)).thenReturn(branch);
        var result=f.service.botInfo("42",3,null);assertEquals(12,result.getLongValue("chatId"));assertEquals(11,result.getLongValue("rootChatId"));
        branch.put("spaceId",43L);assertEquals(409,assertThrows(ServiceException.class,()->f.service.botInfo("42",3,null)).getCode());
    }
    @Test void clearBlankReusesWindowAndClearWithRunsCreatesNewRootWithoutDeletingRuns(){
        var f=new Fixture();when(f.mapper.lock(11)).thenReturn(row());assertEquals(11L,f.service.clear("42",11,3).getLong("id"));verify(f.mapper,never()).deleteTree(anyLong(),anyLong());
        when(f.mapper.countRuns(11,7)).thenReturn(1L);when(f.mapper.deleteTree(11,7)).thenReturn(1);when(f.mapper.insert(any())).thenAnswer(i->{Map<String,Object> value=i.getArgument(0);value.put("id",12L);return 1;});when(f.mapper.setRoot(12)).thenReturn(1);
        var fresh=row();fresh.put("id",12L);fresh.put("rootChatId",12L);when(f.mapper.find(12)).thenReturn(fresh);
        assertEquals(12L,f.service.clear("42",11,3).getLong("id"));verify(f.mapper).deleteTree(11,7);verify(f.mapper).setRoot(12);verifyNoInteractions(f.runs);
    }
    @Test void workflowWebInfoUsesActualCurrentCanvasPrefixAndLlmServiceId(){
        var f=new Fixture();var workflow=mock(WorkflowService.class);f.service.useWorkflows(workflow);var agent=f.agents.find(3);agent.setWorkflowId(4L);agent.setConfigJson("{\"openedTool\":\"plugin\"}");
        when(workflow.detail(4L,42L)).thenReturn(JSONObject.of("data","{\"nodes\":[{\"id\":\"node-start::one\"},{\"id\":\"spark-llm::two\",\"data\":{\"nodeParam\":{\"serviceId\":\"model-service\"}}},{\"id\":\"plugin::three\"}]}"));
        var result=f.service.workflowWebInfo("42",3);assertEquals("plugin",result.get("openedTool"));assertEquals(List.of("node-start","model-service","plugin"),result.getJSONArray("config"));
    }
    private static Map<String,Object> row(){var row=new LinkedHashMap<String,Object>();row.put("id",11L);row.put("rootChatId",11L);row.put("spaceId",42L);row.put("ownerUserId",7L);row.put("agentId",3L);row.put("title","New Chat Window");row.put("enabled",1);row.put("deleted",0);row.put("sticky",0);return row;}
    private static class Fixture {
        final ConversationMapper mapper=mock(ConversationMapper.class);final AgentMapper agents=mock(AgentMapper.class);final ResourceAccessService access=mock(ResourceAccessService.class);final DefaultPersonalSpaceService defaults=mock(DefaultPersonalSpaceService.class);
        final ApplicationService applications=mock(ApplicationService.class);final RunService runs=mock(RunService.class);final ConversationService service;
        Fixture(){
            when(defaults.select(eq("42"),isNull(),anyString())).thenReturn(new DefaultPersonalSpaceService.Selection(7L,42L,false));when(defaults.existing(any(),anyString())).thenReturn(42L);when(access.requirePermission(anyString())).thenReturn(7L);
            var agent=new AgentRecord();agent.setId(3L);agent.setSpaceId(42L);agent.setOwnerUserId(7L);agent.setDeleted(0);agent.setVersion(3);agent.setName("流程智能体");agent.setBotType(1);when(agents.find(3L)).thenReturn(agent);
            service=new ConversationService(mapper,agents,access,defaults,applications,runs);
        }
    }
}
