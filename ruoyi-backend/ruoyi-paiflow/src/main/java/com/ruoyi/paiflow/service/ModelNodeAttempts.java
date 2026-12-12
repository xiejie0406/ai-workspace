package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.ModelOperationRecord;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.ModelOperationMapper;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;

/** 模型操作账本到原节点尝试的投影；不创建第二份执行状态。 */
public final class ModelNodeAttempts {
    private ModelNodeAttempts() {}
    public static int ordinal(ModelOperationRecord row){
        var candidate=ModelMessageSources.sourceObject(row.getApprovalJson()).getJSONObject("candidate");
        if(candidate==null)throw error("模型尝试缺少中心批准事实",403);
        return NodeRetryPolicy.ordinal(candidate.get("nodeAttempt"));
    }
    public static JSONArray frames(ModelOperationMapper mapper,ModelOperationRecord row) {
        if(row.getLastSeq()==null||row.getLastSeq()<0||row.getLastSeq()>MAX_FRAMES)throw error("模型尝试帧水位无效",403);
        var rows=mapper.frames(row.getId(),0,MAX_FRAMES);if(rows.size()!=row.getLastSeq())throw error("模型尝试原帧不完整",403);
        var frames=new JSONArray();long seq=0;for(var frame:rows){if(frame.getSeq()!=++seq||!Objects.equals(frame.getFrameHash(),sha(frame.getFrameJson())))throw error("模型尝试原帧校验失败",403);frames.add(ModelMessageSources.sourceObject(frame.getFrameJson()));}return frames;
    }
    public static List<ModelOperationRecord> rows(ModelOperationMapper mapper,RunRecord run,JSONObject node,String iterationId) {
        String resource=node.getJSONObject("data").getJSONObject("nodeParam").getString("modelResourceId");
        var all=mapper.forRunResource(run.getId(),resource);if(all.size()>1000)throw error("模型尝试来源超过预算",503);
        var task=ModelMessageSources.sourceObject(run.getAssignmentJson());var result=new ArrayList<ModelOperationRecord>();
        for(var row:all)if(Objects.equals(node.get("id"),row.getNodeId())&&Objects.equals(run.getLeaseId(),row.getLeaseId())&&Objects.equals(run.getAttempt(),row.getAttempt())&&Objects.equals(iterationId,row.getIterationId())){
            var candidate=ModelMessageSources.sourceObject(row.getApprovalJson()).getJSONObject("candidate");
            if(!Objects.equals(run.getId(),row.getRunId())||!Objects.equals(run.getOwnerUserId(),row.getOwnerUserId())||!Objects.equals(run.getSpaceId(),row.getSpaceId())||!Objects.equals(run.getWorkflowVersionId(),row.getWorkflowVersionId())||!Objects.equals(task.get("dslHash"),row.getDslHash())||candidate==null||!Objects.equals(node.get("id"),candidate.get("nodeId"))||!Objects.equals(iterationId,candidate.get("iterationId"))||!ToolSchema.same(node,ModelMessageSources.sourceObject(candidate.getString("nodeJson"))))throw error("模型尝试不属于当前固定节点实例",403);
            result.add(row);
        }
        return result;
    }
    public static List<NodeAttemptLedger.Fact> facts(ModelOperationMapper mapper,RunRecord run,JSONObject node,List<ModelOperationRecord> rows) {
        var result=new ArrayList<NodeAttemptLedger.Fact>();
        for(var row:rows){
            var frames=frames(mapper,row);boolean token=false;
            if("python".equals(run.getEngineProfile())&&"spark-llm".equals(ModelNodeSemantics.type(node))&&node.getJSONObject("data").getJSONObject("nodeParam").getIntValue("respFormat",0)!=2){
                for(Object raw:frames){var frame=(JSONObject)raw;
                    if("openai".equals(row.getProvider())){var choices=frame.getJSONArray("choices");if(choices!=null&&!choices.isEmpty())token=true;}
                    else {var header=frame.getJSONObject("header");if(header!=null&&header.getIntValue("code")==0)token=true;}
                }
            }
            String state=row.getState();
            if("java".equals(run.getEngineProfile())&&!NodeAttemptLedger.controlFailure(row.getFailureKind())&&Set.of("COMPLETED","FAILED").contains(state)&&row.getFinishSeq()!=null){
                state=JavaRetrySemantics.nodeFailed(node,frames)?"FAILED":"COMPLETED";
            }
            boolean closedDecision="python".equals(run.getEngineProfile())&&!NodeAttemptLedger.controlFailure(row.getFailureKind())&&"decision-making".equals(ModelNodeSemantics.type(node))&&Set.of("FAILED","CANCELLED").contains(state)&&Integer.valueOf(1).equals(row.getStopConfirmed())&&row.getStopProofId()!=null;
            if("python".equals(run.getEngineProfile())&&!NodeAttemptLedger.controlFailure(row.getFailureKind())&&(Set.of("COMPLETED","FAILED").contains(state)&&row.getFinishSeq()!=null||closedDecision)){
                // Provider结束与节点输出解析是两层事实；Decision原错误会返回DEFAULT。
                try {var outputs=CompletedModelOutputs.project(node,frames);OriginalNodeOutputSchema.validate(node,outputs);state="COMPLETED";}
                catch(com.ruoyi.common.exception.ServiceException ex){if(!Integer.valueOf(403).equals(ex.getCode()))throw ex;state="FAILED";}
            }
            result.add(new NodeAttemptLedger.Fact(ordinal(row),row.getId(),state,Integer.valueOf(1).equals(row.getStopConfirmed()),row.getStopProofId(),token,row.getFailureKind()));
        }
        return result;
    }
}
