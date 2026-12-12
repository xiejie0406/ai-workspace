package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.fasterxml.jackson.databind.*;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.*;

/** 原AbstractNodeExecutor/RetryConfig的Java专用语义；物理失败证明仍由共同账本裁决。 */
public final class JavaRetrySemantics {
 private JavaRetrySemantics(){}
 private static final ObjectMapper MAPPER=new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,false);
 private record Parsed(Boolean shouldRetry,Integer maxRetries,Integer errorStrategy,Float timeout,Map<String,Object> customOutput,Integer retryStrategy,Float retryInterval){}
 private static Parsed parsed(JSONObject node){String type=ModelNodeSemantics.type(node);if(!Set.of("node-start","node-end","spark-llm","plugin").contains(type))throw error("原Java只有四类执行器的重试语义",422);Object raw=node.getJSONObject("data").get("retryConfig");if(raw==null)return null;if(!(raw instanceof JSONObject))throw error("Java节点retryConfig须为对象",422);try{return MAPPER.convertValue(raw,Parsed.class);}catch(RuntimeException invalid){throw error("Java重试配置不能由原RetryConfig解析",422);}}
 public static NodeRetryPolicy.Config config(JSONObject node){var p=parsed(node);if(p==null)return new NodeRetryPolicy.Config(false,0,0,0,new JSONObject(),false);int max=p.maxRetries()==null?0:p.maxRetries();if(max<0)throw error("Java节点重试次数不能为负数",422);Float timeout=p.timeout();if(timeout!=null&&(!Float.isFinite(timeout)||timeout<0))throw error("Java节点timeout须为有限非负数",422);int strategy=p.errorStrategy()==null?0:p.errorStrategy();if(strategy==1&&p.customOutput()==null)throw error("Java固定错误输出策略须提供customOutput对象",422);JSONObject output=p.customOutput()==null?new JSONObject():JSON.parseObject(JSON.toJSONString(p.customOutput(),JSONWriter.Feature.WriteMapNullValue));RunJsonBoundary.check(output,65536);return new NodeRetryPolicy.Config(true,Boolean.TRUE.equals(p.shouldRetry())?max:0,timeout!=null&&timeout>0.001?timeout.doubleValue():0,strategy,output,false);}
 /** timeout和interval先按原Float解析，再以float乘法/long截断，不套Python秒数默认值。 */
 public static long timeoutMillis(JSONObject node){var p=parsed(node);config(node);return p==null||p.timeout()==null||p.timeout()<=0.001?0:(long)(p.timeout()*1000);}
 public static long backoffMillis(JSONObject node,int nextOrdinal){if(nextOrdinal<1)throw error("Java退避对应下一次正序号",422);var p=parsed(node);config(node);if(p==null||p.retryInterval()==null)return 0;float interval=p.retryInterval();if(!Float.isFinite(interval))throw error("Java退避间隔必须有限",422);if(interval<=0)return 0;long base=(long)(interval*1000);int strategy=p.retryStrategy()==null?0:p.retryStrategy();return switch(strategy){case 1->{try{yield Math.multiplyExact(base,nextOrdinal);}catch(ArithmeticException overflow){throw error("Java线性退避超出运行预算",422);}}case 2->{double value=base*Math.pow(2,nextOrdinal-1);if(!Double.isFinite(value)||value>Long.MAX_VALUE)throw error("Java指数退避超出运行预算",422);yield(long)value;}default->base;};}
 /** Java原formatOutputs没有JSON解析分支：合法原文本（含length）仍是节点成功。 */
 public static boolean nodeFailed(JSONObject node,JSONArray actualFrames){if(!"spark-llm".equals(ModelNodeSemantics.type(node)))throw error("Java模型失败推导只接原LLM节点",422);var projection=JavaModelSemantics.projection(actualFrames);JavaModelSemantics.outputs(node,projection);return false;}
 public static boolean nodeFailed(JSONObject node,List<JSONObject> actualFrames){return nodeFailed(node,new JSONArray(actualFrames));}
 public static JSONObject fallback(JSONObject node){var policy=config(node);if(!policy.enabled())throw error("Java无retryConfig时仅中断",409);String status=policy.errorStrategy()==1?"ERR_CODE_MSG":policy.errorStrategy()==2?"ERR_FAIL_CONDITION":"ERR_INTERUPT";return JSONObject.of("status",status,"outputs",policy.errorStrategy()==1?JSON.parseObject(policy.customOutput().toJSONString(JSONWriter.Feature.WriteMapNullValue)):new JSONObject(),"errorOutputs",parsed(node).customOutput()==null?null:JSON.parseObject(policy.customOutput().toJSONString(JSONWriter.Feature.WriteMapNullValue)),"route",policy.errorStrategy()==1?"normal":policy.errorStrategy()==2?"failure":"interrupt");}
}
