package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;

/** 固定原RPA协议的私有物理出口；断开HTTP不等于远端机器人停止。 */
public interface RpaExecutionProvider {
    record Request(String operationId,long ownerUserId,long spaceId,JSONObject payload,int timeoutSeconds,RpaRuntimeProperties.Profile profile) {}
    record StopResult(boolean stopped,String proofId) {}
    interface Sink {
        boolean active();
        void frame(JSONObject original);
        /** 仅当已读到远端明确finish事件；失败仍须先保存原非零错误帧。 */
        void terminal(boolean providerFailed);
        /** failureKind只允许固定协议分类，不传私有异常正文。 */
        void uncertain(String failureKind,boolean sendAttempted);
    }
    void execute(Request request,Sink sink);
    StopResult stop(Request request);
}
