package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import java.util.Set;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原Python节点重试适用范围与固定配置；不以Worker的重试声明签发新调用。 */
public final class NodeRetryPolicy {
    private NodeRetryPolicy() {}
    private static final Set<String> NON_STREAM=Set.of("database","plugin","ifly-code","decision-making","knowledge-base","extractor-parameter");
    private static final Set<String> STREAM=Set.of("spark-llm","agent","knowledge-pro-base","flow");
    public record Config(boolean enabled,int maxRetries,double timeoutSeconds,int errorStrategy,JSONObject customOutput,boolean streaming) {
        public JSONObject finalOutputs(){return errorStrategy==1?JSON.parseObject(customOutput.toJSONString()):new JSONObject();}
    }
    public static Config python(JSONObject node) {
        String type=ModelNodeSemantics.type(node);
        var data=node.getJSONObject("data");Object value=data==null?null:data.get("retryConfig");
        if(value==null)return new Config(false,0,60,0,new JSONObject(),STREAM.contains(type));
        if(!(value instanceof JSONObject raw))throw error("节点重试配置必须为对象",422);
        boolean should=ModelNodeOptions.bool(raw.getOrDefault("shouldRetry",false),"shouldRetry");
        int max;
        try {max=ModelNodeOptions.integer(raw.getOrDefault("maxRetries",0),"maxRetries").intValueExact();}
        catch(ArithmeticException ex){throw error("节点重试次数超出范围",422);}
        if(max<0)throw error("节点重试次数不能为负数",422);
        double timeout=ModelNodeOptions.floating(raw.getOrDefault("timeout",60),"timeout");
        int strategy;
        try {strategy=ModelNodeOptions.integer(raw.getOrDefault("errorStrategy",0),"errorStrategy").intValueExact();}
        catch(ArithmeticException ex){throw error("节点失败策略超出范围",422);}
        Object output=raw.getOrDefault("customOutput",new JSONObject());
        if(!(output instanceof JSONObject custom))throw error("节点失败固定输出必须为对象",422);
        // 原Python对非枚举整数走中断分支；不将其改成失败默认值。
        return new Config(should&&(NON_STREAM.contains(type)||STREAM.contains(type)),max,timeout,strategy,JSON.parseObject(custom.toJSONString()),STREAM.contains(type));
    }
    public static int ordinal(Object value) {
        if(value==null)return 0;
        if(!(value instanceof Byte||value instanceof Short||value instanceof Integer||value instanceof Long))throw error("节点尝试序号必须为整数",400);
        long number=((Number)value).longValue();if(number<0||number>Integer.MAX_VALUE)throw error("节点尝试序号超出范围",400);return (int)number;
    }
    /** 首次调用继续使用原绑定与原幂等字节。 */
    public static void bind(JSONObject binding,int ordinal) {if(ordinal<0)throw error("节点尝试序号无效",400);if(ordinal>0)binding.put("nodeAttempt",ordinal);}
}
