package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.RunMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原官方Tool直调路径只复用同Run/租约的唯一Tool操作；不为直调另建任务。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class OriginalTtsOperationAdapter {
 private final RunMapper runs;private final ToolOperationService operations;
 public OriginalTtsOperationAdapter(RunMapper runs,ToolOperationService operations){this.runs=runs;this.operations=operations;}
 public JSONObject start(String runId,WorkerIdentityService.Principal worker,String lease,int attempt,String nodeId,String iteration,String key,JSONObject body){return start(runId,worker,lease,attempt,nodeId,iteration,0,key,body);}
 public JSONObject start(String runId,WorkerIdentityService.Principal worker,String lease,int attempt,String nodeId,String iteration,int nodeAttempt,String key,JSONObject body){
  NodeRetryPolicy.ordinal(nodeAttempt);
  if(key==null||!key.matches("[A-Za-z0-9_-]{8,128}"))throw error("原TTS调用须带本次稳定请求编号",400);if(body==null)throw error("原TTS正文不能为空",400);RunJsonBoundary.check(body,32768);RunJsonBoundary.fields(body,Set.of("text","vcn"),Set.of("speed"));
  var run=runs.find(runId);if(run==null)throw error("正式语音运行不存在",404);var source=ModelMessageSources.sourceObject(run.getAssignmentJson());var node=DataWorkerOperationService.find(source.getJSONObject("dsl"),nodeId);var param=node==null?null:node.getJSONObject("data").getJSONObject("nodeParam");if(param==null||!ManagedOriginalTtsProducer.TTS_PLUGIN.equals(param.get("pluginId")))throw error("原语音请求不是当前固定TTS节点",403);
  String resource=param.getString("toolResourceId");var scope=JSONObject.of("leaseId",lease,"attempt",attempt);var descriptor=operations.resource(runId,worker,resource,scope);
  int speed=50;if(body.get("speed")!=null)try{Object value=body.get("speed");speed=value instanceof Number n?n.intValue():Integer.parseInt(value.toString());if(value instanceof Number n&&n.doubleValue()!=speed)throw new IllegalArgumentException();}catch(RuntimeException invalid){throw error("原TTS语速无效",422);}
  if(!(body.get("text") instanceof String text)||text.isEmpty()||!(body.get("vcn") instanceof String voice)||voice.isBlank()||speed<0||speed>100)throw error("原TTS文本、声线或语速无效",422);
  var originalInputs=JSONObject.of("text",text,"vcn",voice,"speed",speed);var legacy="java".equals(run.getEngineProfile())?JSONObject.of("ttsInputs",originalInputs):ToolSchema.expected(node,originalInputs,descriptor);
  var request=JSONObject.of("leaseId",lease,"attempt",attempt,"nodeId",nodeId,"operation","read".equals(descriptor.get("effectClass"))?"tools.read":"tools.invoke","idempotencyKey",key,"parameters",JSONObject.of("kind","tool","provider","spark-link","resourceId",resource,"resourceVersion",descriptor.get("version"),"resourceBindings",new JSONObject(),"legacyPayload",legacy));if(iteration!=null)request.put("iterationId",iteration);NodeRetryPolicy.bind(request,nodeAttempt);
  var ack=operations.start(runId,worker,request);requireAck(ack,runId,lease,attempt,nodeId,iteration,nodeAttempt);return response(runId,ack);
 }
 public JSONObject status(String run,WorkerIdentityService.Principal worker,String operation,String lease,int attempt,String nodeId,String iteration,int nodeAttempt,boolean cancel){NodeRetryPolicy.ordinal(nodeAttempt);var body=JSONObject.of("leaseId",lease,"attempt",attempt);var ack=operations.status(run,worker,operation,body);requireAck(ack,run,lease,attempt,nodeId,iteration,nodeAttempt);var record=runs.find(run);var source=record==null?null:ModelMessageSources.sourceObject(record.getAssignmentJson());var node=source==null?null:DataWorkerOperationService.find(source.getJSONObject("dsl"),ack.getString("nodeId"));if(node==null||!ManagedOriginalTtsProducer.TTS_PLUGIN.equals(node.getJSONObject("data").getJSONObject("nodeParam").get("pluginId")))throw error("操作不是当前固定TTS节点",403);return response(run,cancel?operations.cancel(run,worker,operation,body):ack);}
 private static void requireAck(JSONObject ack,String run,String lease,int attempt,String node,String iteration,int nodeAttempt){if(!Objects.equals(run,ack.get("runId"))||!Objects.equals(lease,ack.get("leaseId"))||attempt!=ack.getIntValue("attempt")||!Objects.equals(node,ack.get("nodeId"))||!Objects.equals(iteration,IterationOperationScope.read(ack.get("iterationId")))||nodeAttempt!=NodeRetryPolicy.ordinal(ack.get("nodeAttempt")))throw error("语音回执不属于同一Run、租约、节点轮次或重试序号",409);}
 static JSONObject response(String run,JSONObject ack){
  if("COMPLETED".equals(ack.get("state"))){var receipt=ack.getJSONObject("legacyResponse");var p=receipt==null?null:receipt.getJSONObject("payload");var text=p==null?null:p.getJSONObject("text");var original=text==null?null:ModelMessageSources.sourceObject(text.getString("text"));if(original==null||original.getIntValue("code")!=0||original.getJSONObject("data")==null||!(original.getJSONObject("data").get("voice_url") instanceof String ref)||!ref.matches("paiflow-file:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw error("原语音操作没有可信私有音频成果",409);return original;}
  return JSONObject.of("code",Set.of("FAILED","CANCELLED","EFFECT_UNKNOWN").contains(ack.getString("state"))?25000:202,"message","EFFECT_UNKNOWN".equals(ack.get("state"))?"语音外部结果待核对；请回读同一操作":"语音操作尚未产生可交付成果","sid",ack.get("operationId"),"data",JSONObject.of("schemaVersion","paiflow.tts.operation.v1","runId",run,"operationId",ack.get("operationId"),"state",ack.get("state"),"stopped",ack.get("stopped"),"proofId",ack.get("proofId")));
 }
}
