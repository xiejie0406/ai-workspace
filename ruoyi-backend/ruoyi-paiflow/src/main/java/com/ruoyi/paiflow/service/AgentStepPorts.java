package com.ruoyi.paiflow.service;

import java.time.Instant;
import java.util.function.Function;

/** 仅中心内部使用。调用方不能用Worker提供的prompt/action替代已落账本。 */
public final class AgentStepPorts {
    private AgentStepPorts() {}
    public record Command(WorkerIdentityService.Principal worker,String runId,String leaseId,int attempt,String nodeId,String iterationId,
        String agentOperationId,long expectedOrdinal,String transcriptHash,String requestKey) {}
    /** JSON字段均为中心固定快照，不包含凭据、URL或Worker自报工具回执。 */
    public record Snapshot(String operationId,String runId,String leaseId,int attempt,String nodeId,String iterationId,
        long ownerUserId,long spaceId,String fingerprint,String payloadJson,String resourcesJson,
        String modelResourceId,String modelOptionsJson,String contextJson,Instant fixedClock,Instant deadline,
        int maxSteps,int maxModelCalls,boolean active) {}
    public record Step(String stepId,String operationId,long ordinal,String kind,String resourceId,
        String requestJson,String requestHash,Instant deadline) {}
    public record Receipt(String resultJson,String stopProofId) {}
    public record StopResult(boolean stopped,String proofId) {}
    /** 实现方按Space→祖先Run→Run→063 operation锁定，并在同一事务回调执行067账本变更。 */
    public interface ParentPort {
        <T> T authorized(Command command,Function<Snapshot,T> action);
        <T> T current(String operationId,Function<Snapshot,T> action);
        /** completion仅包含原factory从真实transcript派生的frames/outputs；实现方再过原输出边界。 */
        void complete(Snapshot snapshot,String completionJson);
    }
    /** 每个异步回调必须再核父operation活动性；UNKNOWN不得伪造Receipt或stop proof。 */
    public interface Sink {
        boolean active();
        void complete(Receipt receipt);
        void uncertain(String failureKind,boolean sendAttempted);
    }
    public interface CapabilityPort {
        /** 只接067落库且原策略派生的step；物理发送在事务外。 */
        void submit(Snapshot snapshot,Step step,Sink sink);
        StopResult stop(Snapshot snapshot,Step step);
    }
    public interface ReplayPort {
        /** 输入为唯一中心transcript，输出为NEXT或COMPLETE的严格私有协议。 */
        String replay(Snapshot snapshot,String transcriptJson);
    }
}
