package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 固定Run代码→唯一操作→隔离容器证明；所有HTTP都在事务外，不接受Worker自报输出。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","sandbox.enabled"},havingValue="true")
public class SandboxOperationService implements RunEffectControl {
    private record Stage(SandboxOperationRecord row,SandboxRuntimeCatalog.Profile profile,boolean fresh,boolean stop,boolean disclose){}
    private final SandboxOperationMapper operations;private final RunMapper runs;private final SpaceMapper spaces;
    private final RunLeaseService leases;private final SandboxRuntimeCatalog catalog;private final SandboxRunnerPort runner;
    private final CompletedOutputSources sources;private final TransactionTemplate tx;private final Clock clock;
    public SandboxOperationService(SandboxOperationMapper operations,RunMapper runs,SpaceMapper spaces,RunLeaseService leases,
            SandboxRuntimeCatalog catalog,SandboxRunnerPort runner,CompletedOutputSources sources,PlatformTransactionManager manager){
        this(operations,runs,spaces,leases,catalog,runner,sources,manager,Clock.systemUTC());
    }
    SandboxOperationService(SandboxOperationMapper operations,RunMapper runs,SpaceMapper spaces,RunLeaseService leases,
            SandboxRuntimeCatalog catalog,SandboxRunnerPort runner,CompletedOutputSources sources,PlatformTransactionManager manager,Clock clock){
        this.operations=operations;this.runs=runs;this.spaces=spaces;this.leases=leases;this.catalog=catalog;this.runner=runner;this.sources=sources;this.clock=clock;
        tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }
    public Set<String> admit(long space,long owner,JSONObject resources,JSONObject graph,String engine){
        if(!"python".equals(engine))throw error("代码节点只装配原Python消费者",503);var used=new HashSet<String>();int count=0;
        for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if(!"ifly-code".equals(ModelNodeSemantics.type(node)))continue;
            String id=node.getJSONObject("data").getJSONObject("nodeParam").getString("sandboxResourceId");var fixed=catalog.resolvePinned(space,owner,id,resources.getJSONObject(id));
            if(++count>fixed.profile().maxOperations()||SandboxCodeSemantics.timeout(node)>fixed.profile().maxSeconds())throw error("代码节点数量/等待超出固定沙箱用途",403);SandboxCodeSemantics.source(node);used.add(id);
        }
        var actual=new HashSet<String>();for(String id:resources.keySet())if(id.startsWith("sandbox:"))actual.add(id);if(used.isEmpty()||!actual.equals(used))throw error("代码节点与固定沙箱资源不一致",409);return Set.of("sandbox.execute");
    }
    private static JSONObject task(RunRecord run){var value=ModelMessageSources.sourceObject(run.getAssignmentJson());if(value==null||value.getJSONObject("dsl")==null||value.getJSONObject("resourceSnapshots")==null)throw error("代码运行固定快照缺失",409);return value;}
    private RunRecord workerRun(String id,WorkerIdentityService.Principal worker,JSONObject body,boolean active){
        var before=runs.find(id);if(before==null)throw error("代码运行不存在",404);if(spaces.lock(before.getSpaceId())==null)throw error("代码运行空间不存在",403);
        var run=active?leases.requireActiveLease(id,worker,body.getString("leaseId"),RunLeaseService.attempt(body)):leases.lockWorkerRun(id,worker,body.getString("leaseId"),RunLeaseService.attempt(body));
        if(!Objects.equals(before.getSpaceId(),run.getSpaceId())||!"python".equals(run.getEngineProfile())||active&&!"RUNNING".equals(run.getState()))throw error("代码运行状态不可执行",410);RunLeaseService.requireExecutionBegun(run);return run;
    }
    public JSONObject resource(String id,WorkerIdentityService.Principal worker,String resource,JSONObject body){RunJsonBoundary.fields(body,Set.of("leaseId","attempt"),Set.of());return tx.execute(status->{var run=workerRun(id,worker,body,true);return catalog.resolvePinned(run.getSpaceId(),run.getOwnerUserId(),resource,task(run).getJSONObject("resourceSnapshots").getJSONObject(resource)).descriptor();});}
    public JSONObject start(String id,WorkerIdentityService.Principal worker,JSONObject body){
        Stage prepared=tx.execute(status->prepare(id,worker,body));if(!prepared.fresh())return ack(prepared.row(),prepared.disclose());
        var params=JSON.parseObject(prepared.row().parametersJson);var binding=binding(prepared.row());JSONObject proof;
        try{proof=runner.submit(prepared.profile(),prepared.row().id,params.getString("code"),binding.getIntValue("gatewaySeconds"),prepared.row().gatewayRequestHash);}
        catch(RuntimeException unknown){unknown(prepared.row().id);return ack(read(prepared.row().id),false);}
        var applied=apply(prepared.row().id,proof);if(applied.stop()&&!stopped(applied.row()))return cancelAtRunner(applied);releaseIfStopped(applied);if(!applied.disclose())throw error("代码执行期间运行权限或租约已变化，结果不披露",403);return ack(applied.row(),true);
    }
    private Stage prepare(String id,WorkerIdentityService.Principal worker,JSONObject body){
        RunJsonBoundary.fields(body,Set.of("leaseId","attempt","nodeId","operation","parameters","idempotencyKey"),Set.of("iterationId","nodeAttempt"));RunJsonBoundary.check(body,2*1024*1024);
        if(!"sandbox.execute".equals(body.get("operation")))throw error("代码操作必须属于固定代码节点",403);
        var run=workerRun(id,worker,body,true);var task=task(run);String nodeId=DataResourceService.text(body.get("nodeId"),255,"代码节点");var node=DataWorkerOperationService.find(task.getJSONObject("dsl"),nodeId);if(node==null||!"ifly-code".equals(ModelNodeSemantics.type(node)))throw error("请求不是固定代码节点",403);
        var params=body.getJSONObject("parameters");if(params==null)throw error("代码操作参数缺失",400);RunJsonBoundary.fields(params,Set.of("language","code","timeoutSeconds"),Set.of());
        String resource=node.getJSONObject("data").getJSONObject("nodeParam").getString("sandboxResourceId");var descriptor=task.getJSONObject("resourceSnapshots").getJSONObject(resource);var fixed=catalog.resolvePinned(run.getSpaceId(),run.getOwnerUserId(),resource,descriptor);
        String iteration=IterationOperationScope.read(body.get("iterationId"));int ordinal=NodeRetryPolicy.ordinal(body.get("nodeAttempt"));
        if(ScopedIterationPolicy.contains(task.getJSONObject("dsl")))ScopedIterationPolicy.requireEventShape(task.getJSONObject("dsl"),nodeId,iteration);else PureIterationPolicy.requireEventScope(task.getJSONObject("dsl"),task.getJSONObject("input"),nodeId,iteration);
        var verifiedInputs=new JSONObject(sources.values(run,task.getJSONObject("dsl"),node,events(run),iteration));SandboxCodeSemantics.inputs(node,verifiedInputs);String code=SandboxCodeSemantics.runner(node,verifiedInputs);int seconds=SandboxCodeSemantics.timeout(node);
        if(!"python".equals(params.get("language"))||!Objects.equals(code,params.get("code"))||!Objects.equals(seconds,params.get("timeoutSeconds"))||seconds>fixed.profile().maxSeconds())throw error("Worker代码/输入/等待偏离原固定节点与可信来源",409);
        var effects=task.getJSONObject("effectPolicy");if(effects==null||effects.getJSONArray("allowedOperations")==null||!effects.getJSONArray("allowedOperations").contains("sandbox.execute"))throw error("当前Run未批准隔离代码操作",403);
        String key=DataRuntimeCatalog.sha(DataResourceService.text(body.get("idempotencyKey"),4096,"代码幂等键")),hash=RunJsonBoundary.hashFull(body);var previous=operations.request(id,run.getLeaseId(),run.getAttempt(),key);
        if(previous!=null){if(!Objects.equals(previous.requestHash,hash)||!Objects.equals(nodeId,SandboxNodeAttempts.node(previous))||!Objects.equals(iteration,SandboxNodeAttempts.scope(previous))||ordinal!=SandboxNodeAttempts.ordinal(previous))throw error("代码幂等键正文或节点轮次冲突",409);return stage(run,previous,false,false);}
        var prior=SandboxNodeAttempts.rows(run,node,iteration,operations);
        NodeAttemptLedger.requireNext(NodeRetryPolicy.python(node),ordinal,SandboxNodeAttempts.facts(node,verifiedInputs,prior));
        if(prior.stream().anyMatch(row->SandboxNodeAttempts.ordinal(row)==ordinal))throw error("同一代码节点尝试不能换键重派",409);if(operations.forRun(id).size()>=fixed.profile().maxOperations())throw error("代码操作预算已用尽",429);
        long remaining=Duration.between(clock.instant(),run.getDeadline().toInstant(ZoneOffset.UTC)).getSeconds();if(remaining<1)throw error("代码运行已超过截止",410);int gatewaySeconds=(int)Math.min(seconds,remaining);
        var row=new SandboxOperationRecord();row.id="sandbox-op:"+UUID.randomUUID();row.runId=id;row.leaseId=run.getLeaseId();row.attempt=run.getAttempt();row.nodeId=IterationOperationScope.ledgerNodeId(nodeId,iteration,ordinal);row.resourceId=resource;row.requestKeyHash=key;row.requestHash=hash;row.inputHash=RunJsonBoundary.hashFull(verifiedInputs);row.codeHash=DataRuntimeCatalog.sha(code);row.gatewayRequestHash=SandboxCodeSemantics.jobHash(row.id,code,gatewaySeconds);row.profileHash=fixed.profile().profileHash();row.parametersJson=RunJsonBoundary.canonicalFull(params);row.state="DISPATCHING";row.deadline=LocalDateTime.ofInstant(clock.instant().plusSeconds(gatewaySeconds),ZoneOffset.UTC);
        row.bindingJson=RunJsonBoundary.canonicalFull(JSONObject.of("runId",id,"ownerUserId",run.getOwnerUserId(),"spaceId",run.getSpaceId(),"workflowVersionId",run.getWorkflowVersionId(),"dslHash",task.get("dslHash"),"resourceId",resource,"descriptor",descriptor,"gatewaySeconds",gatewaySeconds,"privateProfile",SandboxRuntimeCatalog.privateSnapshot(fixed.profile())));
        if(iteration!=null||ordinal>0){var scoped=ModelMessageSources.sourceObject(row.bindingJson);scoped.put("nodeId",nodeId);scoped.put("iterationId",iteration);NodeRetryPolicy.bind(scoped,ordinal);row.bindingJson=RunJsonBoundary.canonicalFull(scoped);}
        if(operations.insert(row)!=1)throw error("代码操作账本保存失败",500);return new Stage(row,fixed.profile(),true,false,true);
    }
    private JSONArray events(RunRecord run){var values=new JSONArray();long bytes=0;var events=runs.eventsThrough(run.getId(),0,run.getLastEventSeq(),1001);if(events.size()>1000)throw error("代码来源事件超过预算",413);for(var event:events){bytes+=event.eventJson().getBytes(java.nio.charset.StandardCharsets.UTF_8).length;if(bytes>RunProtocolLimits.EVENT_BYTES)throw error("代码来源字节超过预算",413);values.add(ModelMessageSources.sourceObject(event.eventJson()));}return values;}
    private static JSONObject binding(SandboxOperationRecord row){var value=ModelMessageSources.sourceObject(row.bindingJson);if(value==null)throw error("代码操作固定绑定缺失",409);return value;}
    private Stage stage(RunRecord run,SandboxOperationRecord row,boolean fresh,boolean requestedStop){
        var binding=binding(row);var task=task(run);if(!Objects.equals(row.runId,run.getId())||!Objects.equals(row.leaseId,run.getLeaseId())||row.attempt!=run.getAttempt()||!Objects.equals(binding.getLong("ownerUserId"),run.getOwnerUserId())||!Objects.equals(binding.getLong("spaceId"),run.getSpaceId())||!Objects.equals(binding.getLong("workflowVersionId"),run.getWorkflowVersionId())||!Objects.equals(binding.get("dslHash"),task.get("dslHash"))||!ToolSchema.same(binding.get("descriptor"),task.getJSONObject("resourceSnapshots").get(row.resourceId)))throw error("代码操作与Run/租约/版本固定事实冲突",409);
        var profile=SandboxRuntimeCatalog.restoreSnapshot(binding.getJSONObject("privateProfile"));if(!Objects.equals(row.profileHash,profile.profileHash())||!Objects.equals(row.resourceId,"sandbox:"+profile.profileHash()))throw error("代码操作停止用途与固定资源冲突",409);
        boolean disclose="RUNNING".equals(run.getState())&&run.getDeadline().toInstant(ZoneOffset.UTC).isAfter(clock.instant())&&run.getLeaseExpiresAt()!=null&&run.getLeaseExpiresAt().toInstant(ZoneOffset.UTC).isAfter(clock.instant());
        if(disclose)try{catalog.resolvePinned(run.getSpaceId(),run.getOwnerUserId(),row.resourceId,binding.getJSONObject("descriptor"));}catch(ServiceException revoked){disclose=false;}
        boolean stop=requestedStop||"CANCEL_REQUESTED".equals(row.state)||!disclose;return new Stage(row,profile,fresh,stop,disclose);
    }
    private Stage owned(String id,WorkerIdentityService.Principal worker,String operation,JSONObject body,boolean stop){RunJsonBoundary.fields(body,Set.of("leaseId","attempt"),Set.of());var run=workerRun(id,worker,body,false);var row=operations.lock(operation);if(row==null||!Objects.equals(id,row.runId)||!Objects.equals(run.getLeaseId(),row.leaseId)||run.getAttempt()!=row.attempt)throw error("代码操作不属于当前Run租约",403);if(stop&&!terminal(row)){row.state="CANCEL_REQUESTED";save(row);}return stage(run,row,false,stop);}
    public JSONObject status(String id,WorkerIdentityService.Principal worker,String operation,JSONObject body){var stage=tx.execute(status->owned(id,worker,operation,body,false));if(terminal(stage.row())){releaseIfStopped(stage);if(!stage.disclose())throw error("代码结果所属主体或运行已不可披露",403);return ack(stage.row(),true);}if(stage.stop())return cancelAtRunner(stage);try{var updated=apply(operation,runner.status(stage.profile(),operation,stage.row().gatewayRequestHash));if(updated.stop()&&!stopped(updated.row()))return cancelAtRunner(updated);releaseIfStopped(updated);if(!updated.disclose())throw error("代码结果所属主体或运行已不可披露",403);return ack(updated.row(),true);}catch(ServiceException failure){if(Objects.equals(failure.getCode(),403))throw failure;unknown(operation);return ack(read(operation),false);}}
    public JSONObject cancel(String id,WorkerIdentityService.Principal worker,String operation,JSONObject body){var stage=tx.execute(status->owned(id,worker,operation,body,true));return cancelAtRunner(stage);}
    private JSONObject cancelAtRunner(Stage stage){if(stopped(stage.row())){releaseIfStopped(stage);return ack(stage.row(),false);}try{var updated=apply(stage.row().id,runner.cancel(stage.profile(),stage.row().id,stage.row().gatewayRequestHash));releaseIfStopped(updated);return ack(updated.row(),false);}catch(RuntimeException unavailable){unknown(stage.row().id);return ack(read(stage.row().id),false);}}
    private Stage apply(String id,JSONObject proof){return tx.execute(status->{var before=operations.find(id);if(before==null)throw error("代码操作不存在",404);var runBefore=runs.find(before.runId);if(runBefore==null||spaces.lock(runBefore.getSpaceId())==null)throw error("代码Run范围缺失",409);var run=runs.lock(before.runId);var row=operations.lock(id);var stage=stage(run,row,false,false);if(terminal(row))return stage;
        boolean rejection=Boolean.TRUE.equals(proof.get("rejectionProof"));if(rejection){if(!"failed".equals(proof.get("state"))||!Boolean.TRUE.equals(proof.get("stopped"))||!Objects.equals(row.id,proof.get("jobId"))||!Objects.equals(row.gatewayRequestHash,proof.get("requestHash"))||!Objects.equals(stage.profile().configHash(),proof.get("configHash")))throw error("沙箱明确拒绝证明与当前操作不一致",502);}else SandboxRunnerPort.validate(proof,stage.profile(),row.id,row.gatewayRequestHash);
        row.proofJson=RunJsonBoundary.canonicalFull(proof);row.proofHash=DataRuntimeCatalog.sha(row.proofJson);String state=proof.getString("state");if("completed".equals(state)&&stage.disclose()&&!stage.stop()){row.state="COMPLETED";row.outputText=proof.getString("output");row.outputHash=proof.getString("outputHash");}
        else if("completed".equals(state)){row.state="CANCELLED";} // 实际容器已经完成并停止；中心已撤回消费，不披露其输出。
        else if("failed".equals(state)){row.state="FAILED";}else if("cancelled".equals(state)){row.state=stage.stop()?"CANCELLED":"EFFECT_UNKNOWN";}else if("running".equals(state)){row.state=stage.stop()?"CANCEL_REQUESTED":"RUNNING";}else row.state="EFFECT_UNKNOWN";
        save(row);return stage(run,row,false,stage.stop());});}
    private void unknown(String id){tx.executeWithoutResult(status->{var before=operations.find(id);if(before==null)return;var run=runs.find(before.runId);if(run==null||spaces.lock(run.getSpaceId())==null)return;runs.lock(run.getId());var row=operations.lock(id);if(!terminal(row)){row.state="EFFECT_UNKNOWN";save(row);}});}
    private SandboxOperationRecord read(String id){var row=operations.find(id);if(row==null)throw error("代码操作不存在",404);return row;}
    private void save(SandboxOperationRecord row){if(operations.update(row)!=1)throw error("代码操作版本冲突",409);row.revision++;}
    private static boolean terminal(SandboxOperationRecord row){return Set.of("COMPLETED","FAILED","CANCELLED").contains(row.state);}
    static boolean stopped(SandboxOperationRecord row){if(row.proofJson==null||!Objects.equals(row.proofHash,DataRuntimeCatalog.sha(row.proofJson)))return false;var proof=ModelMessageSources.sourceObject(row.proofJson);var binding=binding(row);return proof!=null&&Boolean.TRUE.equals(proof.get("stopped"))&&Objects.equals(row.id,proof.get("jobId"))&&Objects.equals(row.gatewayRequestHash,proof.get("requestHash"))&&Objects.equals(binding.getJSONObject("descriptor").get("configHash"),proof.get("configHash"));}
    private JSONObject ack(SandboxOperationRecord row,boolean disclose){var b=binding(row);var task=task(runs.find(row.runId));String state=switch(row.state){case "COMPLETED"->"completed";case "FAILED"->"failed";case "CANCELLED"->"cancelled";case "EFFECT_UNKNOWN"->"unknown";default->"running";};var result=JSONObject.of("kind","sandbox","provider","isolated-docker","runId",row.runId,"workflowVersionId",Long.toString(b.getLongValue("workflowVersionId")),"dslHash",task.get("dslHash"),"nodeId",SandboxNodeAttempts.node(row),"resourceId",row.resourceId,"resourceVersion",row.profileHash,"configHash",b.getJSONObject("descriptor").get("configHash"),"operationId",row.id,"state",state,"stopped",stopped(row),"output",disclose&&"COMPLETED".equals(row.state)?row.outputText:null,"outputHash",disclose&&"COMPLETED".equals(row.state)?row.outputHash:null);String iteration=SandboxNodeAttempts.scope(row);int ordinal=SandboxNodeAttempts.ordinal(row);if(iteration!=null)result.put("iterationId",iteration);NodeRetryPolicy.bind(result,ordinal);var node=DataWorkerOperationService.find(task.getJSONObject("dsl"),SandboxNodeAttempts.node(row));if(node!=null&&NodeRetryPolicy.python(node).enabled()){result.put("proofId",SandboxNodeAttempts.physicalStopped(row)?"sandbox-proof:"+row.proofHash:null);result.put("failureKind",SandboxNodeAttempts.failureKind(row));}RunJsonBoundary.check(result,2*1024*1024);return result;}
    private void releaseIfStopped(Stage stage){if(stage.row().released==1||!stopped(stage.row()))return;try{runner.release(stage.profile(),stage.row().id,stage.row().gatewayRequestHash);tx.executeWithoutResult(status->{var before=operations.find(stage.row().id);var run=runs.find(before.runId);if(run==null||spaces.lock(run.getSpaceId())==null)return;runs.lock(run.getId());var row=operations.lock(before.id);if(stopped(row)&&row.released==0){row.released=1;save(row);}});}catch(RuntimeException retained){/* 真实停止证明仍保留；维护任务重试释放，不重派执行。 */}}
    @Override public void requestStopForRun(RunRecord run){var rows=operations.forRun(run.getId());if(rows.size()>64)throw error("代码停止账本超过预算",413);for(var candidate:rows){var row=operations.lock(candidate.id);if(!terminal(row)&&!"EFFECT_UNKNOWN".equals(row.state)&&!"CANCEL_REQUESTED".equals(row.state)){row.state="CANCEL_REQUESTED";save(row);}}}
    @Override public void requireStoppedForRun(RunRecord run){var rows=operations.forRun(run.getId());if(rows.size()>64)throw error("代码停止核对超过预算",413);for(var row:rows)if(!terminal(row)||!stopped(row))throw error("代码容器或实际结果尚未确认，Run不能冒称已停止/完成",409);}
    @Override public void reconcilePending(){for(String id:operations.pending())try{reconcile(id);}catch(RuntimeException retained){/* 保留账本未知，后续限批维护，不重派。 */}}
    /** 既有中心调度入口/定向维护调用；只查状态或停止，不创建新执行。 */
    public void reconcile(String id){Stage stage=tx.execute(status->{var before=operations.find(id);if(before==null)return null;var runBefore=runs.find(before.runId);if(runBefore==null||spaces.lock(runBefore.getSpaceId())==null)return null;var run=runs.lock(before.runId);return stage(run,operations.lock(id),false,false);});if(stage==null)return;if(stopped(stage.row())){releaseIfStopped(stage);return;}if(stage.stop()||"EFFECT_UNKNOWN".equals(stage.row().state)){cancelAtRunner(stage);return;}try{releaseIfStopped(apply(id,runner.status(stage.profile(),id,stage.row().gatewayRequestHash)));}catch(RuntimeException unknown){unknown(id);}}
}
