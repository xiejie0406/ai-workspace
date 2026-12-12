package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConversationMessageTest {
    @Test void originalTextBecomesExactAgentUserInputAndRetriesReturnSameRun(){
        var f=new Fixture();var first=f.start(null);assertEquals("fixture-run",first.runId());assertEquals(21,first.messageId());
        assertEquals("fixture-run",f.start(null).runId());
        verify(f.conversations,times(1)).invoke(eq("42"),eq(11L),eq("app-one"),eq("request-one"),argThat(body->"question".equals(body.getJSONObject("input").get("AGENT_USER_INPUT"))&&body.getJSONObject("input").size()==1));
        verify(f.messages,times(1)).insert(any());
    }
    @Test void arbitraryFilesResumeAndForeignCursorCannotCreateNewRun(){
        var f=new Fixture();assertThrows(ServiceException.class,()->f.start("other-run:1"));
        assertThrows(ServiceException.class,()->f.service.start("42",11,"request-one","app-one",2,"question",null,"resume",null,null));
        assertThrows(ServiceException.class,()->f.service.start("42",11,"request-one","app-one",2,"question",null,null,"https://untrusted.invalid/file",null));
        verify(f.conversations,never()).invoke(anyString(),anyLong(),anyString(),anyString(),any());verify(f.messages,never()).insert(any());
    }
    @Test void mismatchedDisplayedApplicationRevisionOrFixedVersionIsRejected(){
        var f=new Fixture();assertThrows(ServiceException.class,()->f.service.start("42",11,"request-one","app-one",1,"question",null,null,null,null));
        assertThrows(ServiceException.class,()->f.service.start("42",11,"request-one","app-one",2,"question","56",null,null,null));
        verify(f.conversations,never()).invoke(anyString(),anyLong(),anyString(),anyString(),any());
    }
    @Test void historyUsesActualInputAndAcceptedRawFramesAndEndUsesCentreState(){
        var f=new Fixture();var attachment=f.start(null);f.completeWithAnswer();
        when(f.messages.branches(11,42,7)).thenReturn(List.of(Map.of("id",11L,"rootChatId",11L)));when(f.messages.list(11,42,7)).thenAnswer(i->List.of(f.saved.get()));
        var history=f.service.history("42",11).getFirst().getJSONArray("historyList");assertEquals(2,history.size());assertEquals("question",history.getJSONObject(0).get("message"));assertEquals("hello",history.getJSONObject(1).get("message"));assertEquals("COMPLETED",history.getJSONObject(1).get("runState"));
        var page=f.service.page("42",attachment,0,true);assertTrue(page.terminal());assertEquals(2,page.scannedThrough());assertTrue(page.frames().getLast().data().getBooleanValue("end"));
        assertTrue(page.frames().stream().anyMatch(frame->"hello".equals(frame.data().getJSONArray("choices")==null?null:frame.data().getJSONArray("choices").getJSONObject(0).getJSONObject("delta").get("content"))));
    }
    @Test void browserHistoryOrRunInputTamperingCannotReplaceTrustedQuestion(){
        var f=new Fixture();f.start(null);var assignment=JSON.parseObject(f.run.getAssignmentJson());assignment.getJSONObject("input").put("AGENT_USER_INPUT","changed outside original request");f.run.setAssignmentJson(assignment.toJSONString());
        assertThrows(ServiceException.class,()->f.service.cursor("42",new ConversationMessageService.Attachment(21,11,"fixture-run"),null));
    }
    @Test void genericApplicationRunsDoNotBecomeFakeEmptyFormalHistory(){
        var f=new Fixture();when(f.messages.branches(11,42,7)).thenReturn(List.of(Map.of("id",11L,"rootChatId",11L)));when(f.messages.unrepresented(11,42,7)).thenReturn(1L);
        assertEquals(503,assertThrows(ServiceException.class,()->f.service.history("42",11)).getCode());
    }
    @Test void stopOnlyReportsActualCancellationStateWithoutClaimingWorkerStopped(){
        var f=new Fixture();f.start(null);when(f.runs.cancel("fixture-run")).thenReturn(new RunService.View("fixture-run",55,"CANCEL_REQUESTED",1,0,1,"2030-01-01T00:00:00Z",null));
        var result=f.service.stop("42","chat-message:21");assertEquals("CANCEL_REQUESTED",result.get("state"));assertFalse(result.getBooleanValue("stopped"));
    }
    @Test void originalWorkflowListenerWhitespaceThinkingAndFallbackRulesArePreserved(){
        var answer=new StringBuilder();var thinking=new StringBuilder();ConversationMessageService.append(JSONObject.of("code",0,"choices",JSONArray.of(JSONObject.of("delta",JSONObject.of("content"," ","reasoning_content","")))),answer,thinking);assertEquals("",answer.toString());
        ConversationMessageService.append(JSONObject.of("code",0,"choices",JSONArray.of(JSONObject.of("delta",JSONObject.of("content","visible","reasoning_content","original-thinking")))),answer,thinking);assertEquals("visible",answer.toString());assertEquals("visible",thinking.toString());
        assertEquals("Model request failed",ConversationMessageService.fallback(20303));
    }
    @Test void missingAcceptedEventRowsCannotBecomeEmptyCompletedHistory(){
        var f=new Fixture();var attachment=f.start(null);f.run.setState("COMPLETED");f.run.setLastEventSeq(1L);f.run.setResultJson("{\"state\":\"COMPLETED\"}");
        assertEquals(503,assertThrows(ServiceException.class,()->f.service.page("42",attachment,0,true)).getCode());
    }
    @Test void runningOrUnknownOriginalCannotBeReansweredByCreatingAnotherRun(){
        var f=new Fixture();f.start(null);
        assertEquals(409,assertThrows(ServiceException.class,()->f.service.reanswer("42",11,21,"different-key","app-one",2,null)).getCode());
        f.run.setState("EFFECT_UNKNOWN");assertEquals(409,assertThrows(ServiceException.class,()->f.service.reanswer("42",11,21,"different-key","app-one",2,null)).getCode());
        verify(f.conversations,times(1)).invoke(anyString(),anyLong(),anyString(),anyString(),any());
    }
    @Test void formalQuestionPausesOriginalSseAndHistoryRestoresExactOriginalApplication(){
        var f=new Fixture();var attachment=f.start(null);f.pause();f.history();
        var page=f.service.page("42",attachment,0,true);assertTrue(page.terminal());assertEquals(1,page.scannedThrough());
        var end=page.frames().getLast().data();assertTrue(end.getBooleanValue("paused"));assertEquals("RUNNING",f.run.getState());
        var checkpoint=end.getJSONObject("checkpoint");assertEquals("app-one",checkpoint.get("applicationId"));assertEquals(2,checkpoint.getIntValue("applicationRevision"));assertEquals(55,checkpoint.getIntValue("workflowVersionId"));assertEquals(3,checkpoint.getIntValue("revision"));
        assertFalse(page.frames().stream().anyMatch(frame->frame.data().containsKey("finalResult")));
        assertTrue(page.frames().stream().anyMatch(frame->"Choose".equals(frame.data().get("content"))));
        var history=f.service.history("42",11).getFirst().getJSONArray("historyList");assertEquals(2,history.size());assertEquals("Choose",history.getJSONObject(1).get("message"));assertEquals(checkpoint,history.getJSONObject(1).getJSONObject("checkpoint"));assertEquals(JSONArray.of("abort","ignore"),history.getJSONObject(1).getJSONObject("workflowEventData").getJSONArray("workflowOperation"));
    }
    @Test void resumeBindsSameRunAndOriginalOptionReplyWithoutCreatingAnotherMessage(){
        var f=new Fixture();f.start(null);var cp=f.pause();var replies=mock(CheckpointService.class);var provider=mock(org.springframework.beans.factory.ObjectProvider.class);when(provider.getIfAvailable()).thenReturn(replies);f.service.useCheckpointServices(provider);
        var result=f.service.resume("42",11,21,"app-one",2,"checkpoint-one",3,"resume","{\"id\":\"A\",\"text\":\"Alpha\"}","reply-one",null);
        assertEquals("fixture-run:1",result.cursor());assertEquals("fixture-run",result.attachment().runId());
        verify(replies).reply(eq("fixture-run"),eq("checkpoint-one"),argThat(body->body.getLongValue("expectedRevision")==3&&"A".equals(body.get("content"))&&"reply-one".equals(body.get("idempotencyKey"))));
        cp.setState("CONSUMED");cp.setResumeDataJson(JSONObject.of("message",JSONObject.of("event_type","resume","content","A").toJSONString()).toJSONString());f.history();
        var list=f.service.history("42",11).getFirst().getJSONArray("historyList");assertEquals(3,list.size());assertEquals("USER",list.getJSONObject(2).get("reqType"));assertEquals("A",list.getJSONObject(2).get("message"));assertNull(list.getJSONObject(1).get("checkpoint"));
        verify(f.conversations,times(1)).invoke(anyString(),anyLong(),anyString(),anyString(),any());verify(f.messages,times(1)).insert(any());
    }
    @Test void foreignApplicationCheckpointOrCursorCannotWriteReply(){
        var f=new Fixture();f.start(null);f.pause();var replies=mock(CheckpointService.class);var provider=mock(org.springframework.beans.factory.ObjectProvider.class);when(provider.getIfAvailable()).thenReturn(replies);f.service.useCheckpointServices(provider);
        assertThrows(ServiceException.class,()->f.service.resume("42",11,21,"latest-app",2,"checkpoint-one",3,"resume","A","reply-one",null));
        assertThrows(ServiceException.class,()->f.service.resume("42",11,21,"app-one",2,"other-checkpoint",3,"resume","A","reply-one",null));
        assertThrows(ServiceException.class,()->f.service.resume("42",11,21,"app-one",2,"checkpoint-one",3,"resume","A","reply-one","fixture-run:0"));
        verifyNoInteractions(replies);
    }
    private static class Fixture {
        final ConversationService conversations=mock(ConversationService.class);final ConversationMessageMapper messages=mock(ConversationMessageMapper.class);final ApplicationService applications=mock(ApplicationService.class);final WorkflowService workflows=mock(WorkflowService.class);final RunService runs=mock(RunService.class);final RunMapper mapper=mock(RunMapper.class);final CheckpointMapper checkpoints=mock(CheckpointMapper.class);
        final AtomicReference<Map<String,Object>> saved=new AtomicReference<>();final RunRecord run=new RunRecord();final ConversationMessageService service;
        Fixture(){
            when(conversations.authorizedRecord(eq("42"),eq(11L),anyString(),anyBoolean())).thenReturn(Map.of("id",11L,"rootChatId",11L,"spaceId",42L,"ownerUserId",7L,"agentId",3L));
            when(applications.detail("app-one")).thenReturn(JSONObject.of("id","app-one","botId",3,"spaceId",42,"revision",2,"workflowVersionId",55,"state","READY"));
            var graph=JSONObject.of("nodes",JSONArray.of(JSONObject.of("id","node-start::one"),JSONObject.of("id","node-end::two")));
            when(workflows.runtimeSnapshot(55)).thenReturn(new WorkflowService.RuntimeSnapshot(4,55,42,7,"flow","python","fixture-hash","fixture-bytes",graph,new JSONObject(),new JSONObject(),new JSONObject()));
            when(conversations.invoke(eq("42"),eq(11L),eq("app-one"),eq("request-one"),any())).thenReturn(new RunService.View("fixture-run",55,"QUEUED",1,0,0,"2030-01-01T00:00:00Z",null));
            when(messages.request(11,"request-one")).thenAnswer(i->saved.get());when(messages.find(21)).thenAnswer(i->saved.get());when(messages.insert(any())).thenAnswer(i->{Map<String,Object> row=i.getArgument(0);row.put("id",21L);row.put("createTime",LocalDateTime.of(2023,11,14,22,13,19));saved.set(new LinkedHashMap<>(row));return 1;});
            run.setId("fixture-run");run.setSpaceId(42L);run.setOwnerUserId(7L);run.setWorkflowVersionId(55L);run.setRunJsonCodec(RunJsonCodec.V2);run.setEngineProfile("python");run.setState("RUNNING");run.setLeaseId("fixture-lease");run.setAttempt(1);run.setLastEventSeq(0L);run.setUpdateTime(LocalDateTime.of(2023,11,14,22,13,20));
            run.setAssignmentJson(JSONObject.of("dsl",graph,"resourceSnapshots",new JSONObject(),"input",JSONObject.of("AGENT_USER_INPUT","question")).toJSONString());when(mapper.find("fixture-run")).thenReturn(run);when(mapper.eventsThrough(eq("fixture-run"),eq(0L),anyLong(),eq(1001))).thenReturn(List.of());
            service=new ConversationMessageService(conversations,messages,applications,workflows,runs,mapper,checkpoints);
        }
        ConversationMessageService.Attachment start(String cursor){return service.start("42",11,"request-one","app-one",2,"question",null,null,null,cursor);}
        void history(){when(messages.branches(11,42,7)).thenReturn(List.of(Map.of("id",11L)));when(messages.list(11,42,7)).thenAnswer(i->List.of(saved.get()));}
        com.ruoyi.paiflow.domain.CheckpointRecord pause(){
            var assignment=JSON.parseObject(run.getAssignmentJson());assignment.getJSONObject("dsl").getJSONArray("nodes").add(JSONObject.of("id","question-answer::one"));run.setAssignmentJson(assignment.toJSONString());run.setLastEventSeq(1L);
            var cp=new com.ruoyi.paiflow.domain.CheckpointRecord();cp.setId("checkpoint-one");cp.setRunId("fixture-run");cp.setLeaseId("fixture-lease");cp.setAttempt(1);cp.setNodeId("question-answer::one");cp.setState("WAITING");cp.setNeedReply(0);cp.setRevision(3L);cp.setQuestionJson(JSONObject.of("type","option","content","Choose","option",JSONArray.of(JSONObject.of("id","A","text","Alpha","content_type","text"))).toJSONString());when(checkpoints.find("checkpoint-one")).thenReturn(cp);
            var frame=JSONObject.of("id","fixture-run","code",0,"message","Success","workflow_step",JSONObject.of("node",JSONObject.of("id",cp.getNodeId(),"finish_reason","interrupt","inputs",new JSONObject(),"outputs",new JSONObject())),"choices",JSONArray.of(JSONObject.of("finish_reason","interrupt","delta",JSONObject.of("content","","reasoning_content",""))),"event_data",JSONObject.of("event_id",cp.getId(),"event_type","interrupt","need_reply",false,"value",JSON.parseObject(cp.getQuestionJson())));
            var event=JSONObject.of("schemaVersion","paiflow.events.v1","runId","fixture-run","leaseId","fixture-lease","attempt",1,"seq",1,"eventType","checkpoint","timestamp","2023-11-14T22:13:20Z","nodeId",cp.getNodeId(),"payload",JSONObject.of("checkpointId",cp.getId(),"revision",3,"legacyFrame",frame));when(mapper.eventsThrough("fixture-run",0,1,1001)).thenReturn(List.of(new RunMapper.EventRow(1,event.toJSONString())));return cp;
        }
        void completeWithAnswer(){
            run.setState("COMPLETED");run.setLastEventSeq(2L);run.setResultJson("{\"state\":\"COMPLETED\",\"output\":{}}");
            var frame=JSONObject.of("id","fixture-run","code",0,"message","","workflow_step",JSONObject.of("node",JSONObject.of("id","node-end::two","finish_reason","stop","inputs",new JSONObject(),"outputs",new JSONObject())),"choices",JSONArray.of(JSONObject.of("index",0,"delta",JSONObject.of("content","hello","reasoning_content",""))));
            var first=JSONObject.of("schemaVersion","paiflow.events.v1","runId","fixture-run","leaseId","fixture-lease","attempt",1,"seq",1,"eventType","node.completed","timestamp","2023-11-14T22:13:20Z","nodeId","node-end::two","payload",JSONObject.of("legacyFrame",frame));
            var end=JSONObject.of("schemaVersion","paiflow.events.v1","runId","fixture-run","leaseId","fixture-lease","attempt",1,"seq",2,"eventType","run.completed","timestamp","2023-11-14T22:13:20Z","payload",JSONObject.of("state","COMPLETED"));
            when(mapper.eventsThrough("fixture-run",0,2,1001)).thenReturn(List.of(new RunMapper.EventRow(1,first.toJSONString()),new RunMapper.EventRow(2,end.toJSONString())));
        }
    }
}
