package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.AgentStepMapper;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;
/** 直接汇总两种真实模型操作源，无第二套配额余额。调用方持同Run锁。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentStepModelBudget {
 private final AgentStepMapper mapper;public AgentStepModelBudget(AgentStepMapper mapper){this.mapper=mapper;}
 /** 普通模型Policy另行计同Run图片预留，保留此四参入口避免重复加图片。 */
 public long reserved(String run,String resource,String provider,Integer providerDefaultMaxTokens){return reserved(run,resource,provider,providerDefaultMaxTokens,null,false);}
 /** Agent端没有普通Policy的imageReserved循环，须把固定实际base64字节纳入同一次总额。 */
 public long reserved(String run,String resource,String provider,Integer providerDefaultMaxTokens,JSONObject fixedResources){return reserved(run,resource,provider,providerDefaultMaxTokens,fixedResources,true);}
 private long reserved(String run,String resource,String provider,Integer providerDefaultMaxTokens,JSONObject fixedResources,boolean images){long total=0;for(var row:mapper.modelReservations(run,resource)){JSONObject parameters;if(row.get("parametersJson") instanceof String encoded)parameters=JSON.parseObject(encoded);else{var request=JSON.parseObject((String)row.get("requestJson"));var profile=JSON.parseObject((String)row.get("profileJson"),AgentRuntimeProperties.Profile.class);parameters=JSONObject.of("provider",provider,"modelName",request.get("model"),"mode","chat","messages",request.get("messages"),"options",AgentRuntimeCatalog.modelOptions(profile));}try{long reserved=ManagedModelInvocationPolicy.reservation(parameters,(String)row.get("engine"),providerDefaultMaxTokens);if(images)reserved=Math.addExact(reserved,ModelImageSources.reservedBytes(parameters,ModelImageSources.withCallSnapshot(fixedResources,ModelImageSources.operationSnapshot((String)row.get("approvalJson")))));total=Math.addExact(total,reserved);}catch(ArithmeticException overflow){throw error("模型运行预留预算溢出",429);}}return total;}
}
