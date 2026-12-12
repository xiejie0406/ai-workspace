package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
/** 原compute-only Agent传输；唯一运行/资源/结果账本仍在若依中心。 */
public interface AgentExecutionProvider {
 record Request(String operationId,long ownerUserId,long spaceId,JSONObject payload,int timeoutSeconds,AgentRuntimeProperties.Profile profile){@Override public String toString(){return "AgentExecutionRequest[redacted]";}}
 record StopResult(boolean stopped,String proofId){}
 interface Sink {boolean active();void frame(JSONObject frame);void terminal(boolean providerFailed);void uncertain(String failureKind,boolean attempted);}
 void execute(Request request,Sink sink);
 StopResult stop(Request request);
}
