package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
/** 专业RAG原SSE的私有物理出口；断开连接不能伪造远端停止。 */
public interface KnowledgeProExecutionProvider {
 record Request(String operationId,long ownerUserId,long spaceId,long modelId,JSONObject payload,int timeoutSeconds,KnowledgeProRuntimeCatalog.Profile profile){@Override public String toString(){return "KnowledgeProRequest[redacted]";}}
 record StopResult(boolean stopped,String proofId){}
 interface Sink{boolean active();void frame(JSONObject original);void terminal(boolean providerFailed);void uncertain(String reason,boolean sendAttempted);}
 void execute(Request request,Sink sink);StopResult stop(Request request);
}
