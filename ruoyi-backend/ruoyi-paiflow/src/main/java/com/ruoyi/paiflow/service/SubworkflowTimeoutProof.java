package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原Flow逐帧等待超时的中心时间证明；不接受Worker时钟或Worker声明的停止。 */
final class SubworkflowTimeoutProof {
    private SubworkflowTimeoutProof() {}
    record Output(long sequence,Instant at) {}
    static boolean expired(double seconds,Output output,Instant now){
        if(!Double.isFinite(seconds)||seconds<=0||seconds>600||output==null||output.at()==null||output.sequence()<0||now==null)throw error("子流程逐帧超时事实无效",403);
        return !now.isBefore(output.at().plusNanos((long)(seconds*1_000_000_000L)));
    }
    static JSONObject create(double seconds,Output output,Instant now){
        if(!expired(seconds,output,now))throw error("子流程尚未达到固定逐帧等待期限",409);
        return JSONObject.of("timeoutSeconds",seconds,"lastOutputSeq",output.sequence(),"lastOutputAt",output.at().toString(),"observedAt",now.toString());
    }
    static void require(JSONObject proof,double seconds,Output actual,Instant now){
        try {
            if(proof==null||!proof.keySet().equals(Set.of("timeoutSeconds","lastOutputSeq","lastOutputAt","observedAt"))||!(proof.get("timeoutSeconds") instanceof Number n)||Double.compare(n.doubleValue(),seconds)!=0||!(proof.get("lastOutputSeq") instanceof Number s)||s.longValue()!=actual.sequence()||!Objects.equals(proof.get("lastOutputAt"),actual.at().toString()))throw new IllegalArgumentException();
            var observed=Instant.parse(proof.getString("observedAt"));if(observed.isAfter(now)||!expired(seconds,actual,observed))throw new IllegalArgumentException();
        }catch(RuntimeException invalid){throw error("子流程超时不属于同一固定配置和中心输出时间",403);}
    }
}
