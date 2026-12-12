package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.SandboxOperationMapper;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 代码输出来自中心同租约物理沙箱证明；不能使用Worker事件自报值当作代码结果。 */
final class SandboxCompletedSources {
    static List<NodeAttemptLedger.Fact> attemptFacts(RunRecord run,JSONObject node,Map<String,Object> inputs,SandboxOperationMapper mapper,String iteration){return SandboxNodeAttempts.facts(node,inputs,SandboxNodeAttempts.rows(run,node,iteration,mapper));}
    static JSONObject completed(RunRecord run,JSONObject node,Map<String,Object> inputs,SandboxOperationMapper mapper){
        return completed(run,node,inputs,mapper,null);
    }
    static JSONObject completed(RunRecord run,JSONObject node,Map<String,Object> inputs,SandboxOperationMapper mapper,String iteration){
        var rows=SandboxNodeAttempts.rows(run,node,iteration,mapper);var row=SandboxNodeAttempts.latest(node,inputs,rows);if(!"COMPLETED".equals(row.state)||!SandboxNodeAttempts.physicalStopped(row)||row.outputText==null||!Objects.equals(row.outputHash,DataRuntimeCatalog.sha(row.outputText)))throw error("代码节点没有可确认的沙箱完成输出",403);
        var task=ModelMessageSources.sourceObject(run.getAssignmentJson());var binding=ModelMessageSources.sourceObject(row.bindingJson);String resource=node.getJSONObject("data").getJSONObject("nodeParam").getString("sandboxResourceId");var descriptor=task.getJSONObject("resourceSnapshots").getJSONObject(resource);var profile=SandboxRuntimeCatalog.restoreSnapshot(binding.getJSONObject("privateProfile"));var parameters=ModelMessageSources.sourceObject(row.parametersJson);String code=SandboxCodeSemantics.runner(node,inputs);int gatewaySeconds=binding.getIntValue("gatewaySeconds");
        if(!Objects.equals(row.resourceId,resource)||!ToolSchema.same(descriptor,binding.get("descriptor"))||!Objects.equals(binding.getLong("ownerUserId"),run.getOwnerUserId())||!Objects.equals(binding.getLong("spaceId"),run.getSpaceId())||!Objects.equals(binding.getLong("workflowVersionId"),run.getWorkflowVersionId())||!Objects.equals(binding.get("dslHash"),task.get("dslHash"))||!Objects.equals(profile.profileHash(),row.profileHash)||!Objects.equals(row.inputHash,RunJsonBoundary.hashFull(new JSONObject(inputs)))||!Objects.equals(code,parameters.get("code"))||!Objects.equals(row.codeHash,DataRuntimeCatalog.sha(code))||!Objects.equals(parameters.get("timeoutSeconds"),SandboxCodeSemantics.timeout(node))||gatewaySeconds<1||gatewaySeconds>SandboxCodeSemantics.timeout(node)||gatewaySeconds>profile.maxSeconds()||row.deadline.isAfter(run.getDeadline())||!Objects.equals(row.gatewayRequestHash,SandboxCodeSemantics.jobHash(row.id,code,gatewaySeconds)))throw error("代码完成证明偏离固定代码、输入或隔离用途",409);
        var proof=ModelMessageSources.sourceObject(row.proofJson);SandboxRunnerPort.validate(proof,profile,row.id,row.gatewayRequestHash);if(!"completed".equals(proof.get("state"))||!Objects.equals(row.outputText,proof.get("output"))||!Objects.equals(row.outputHash,proof.get("outputHash")))throw error("代码完成账本与真实容器输出不一致",409);
        var output=SandboxCodeSemantics.output(node,inputs,row.outputText);OriginalNodeOutputSchema.validate(node,output);return output;
    }
}
