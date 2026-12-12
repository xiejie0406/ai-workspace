package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 私有固定窗口层；真实节点输入与进入顺序另由CompletedOutputSources核验。 */
class ScopedPythonHistorySnapshotTest {
    record Fixture(RunHistoryService service,RunRecord run,JSONObject node){}
    Fixture fixture(){
        var graph=IterationExecutionScopesTest.graph();var node=DataWorkerOperationService.find(graph,"spark-llm::inside");node.getJSONObject("data").getJSONObject("nodeParam").put("enableChatHistory",true);
        var run=new RunRecord();run.setId("run");run.setLeaseId("lease");run.setAttempt(1);run.setSpaceId(8L);run.setOwnerUserId(7L);run.setWorkflowId(4L);run.setWorkflowVersionId(5L);run.setEngineProfile("python");run.setAssignmentJson(JSONObject.of("runId","run","engineProfile","python","dslHash","hash","dsl",graph,"input",new JSONObject()).toJSONString());
        var histories=mock(RunHistoryMapper.class);when(histories.context("run")).thenReturn(Map.of("runId","run","spaceId",8L,"workflowId",4L,"ownerUserId",7L,"flowId","flow","appId","app","chatId","17"));
        var snapshot=JSONObject.of("runId","run","leaseId","lease","attempt",1,"workflowVersionId",5L,"dslHash","hash","spaceId",8L,"ownerUserId",7L,"workflowId",4L,"flowId","flow","userId","ruoyi:7","appId","app","chatId","17","inputHash",RunJsonBoundary.hashFull(new JSONObject()),"history",JSONArray.of(JSONObject.of("nodeID",node.get("id"),"chat_history",JSONArray.of(JSONObject.of("role","user","content","旧问"),JSONObject.of("role","assistant","content","旧答")))),"historyV2",new JSONArray());
        when(histories.pythonSnapshot("run",1)).thenReturn(Map.of("runId","run","leaseId","lease","attempt",1,"historyRef","fixed-ref","snapshotHash",RunJsonBoundary.hashFull(snapshot),"snapshotJson",RunJsonBoundary.canonicalFull(snapshot)));
        return new Fixture(new RunHistoryService(histories,null,null,null),run,node);
    }
    @Test void everyOriginalBatchReadsSameFrozenNamedNodeWindowWithIndependentCopies(){
        var f=fixture();var first=f.service.pythonSnapshot(f.run,f.node,"iteration::outer:0/iteration::inner:0");first.getJSONArray("history").getJSONObject(0).put("content","本轮不能污染其他轮");
        var second=f.service.pythonSnapshot(f.run,f.node,"iteration::outer:0/iteration::inner:1");assertEquals("旧问",second.getJSONArray("history").getJSONObject(0).get("content"));assertEquals("fixed-ref",second.get("historyRef"));assertEquals(first.get("historyHash"),second.get("historyHash"));
    }
    @Test void innerHistoryCannotMasqueradeAsRootOrAnotherContainer(){
        var f=fixture();assertEquals(403,assertThrows(ServiceException.class,()->f.service.pythonSnapshot(f.run,f.node)).getCode());assertEquals(403,assertThrows(ServiceException.class,()->f.service.pythonSnapshot(f.run,f.node,"iteration::other:0/iteration::inner:0")).getCode());
    }
}
