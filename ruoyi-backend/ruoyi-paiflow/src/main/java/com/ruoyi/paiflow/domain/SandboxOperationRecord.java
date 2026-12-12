package com.ruoyi.paiflow.domain;
/** 同Run固定代码与物理执行回执；没有第二套Run状态。 */
public class SandboxOperationRecord {
    public String id,runId,leaseId,nodeId,resourceId,requestKeyHash,requestHash,inputHash,codeHash;
    public String gatewayRequestHash,profileHash,bindingJson,parametersJson,state,proofJson,proofHash,outputText,outputHash;
    public int attempt,released;
    public long revision;
    public java.time.LocalDateTime deadline;
}
