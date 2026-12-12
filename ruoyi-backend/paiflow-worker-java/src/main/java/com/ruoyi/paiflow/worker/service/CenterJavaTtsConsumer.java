package com.ruoyi.paiflow.worker.service;

import com.alibaba.fastjson2.JSON;
import com.iflytek.astron.workflow.engine.domain.NodeState;
import com.iflytek.astron.workflow.engine.context.EngineContextHolder;
import java.util.*;

/** 保留原Java TTS参数/输出算法，私有语音请求及文件登记只在中心生产端执行。 */
public final class CenterJavaTtsConsumer {
    private CenterJavaTtsConsumer() { }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> call(NodeState state,Map<String,Object> inputs) {
        var p=state.node().getData().getNodeParam();
        var scope=ExecutionScope.current();
        String version=string(p.get("version"));if(version==null||version.isEmpty())version="V1.0";
        String ref=string(p.get("toolResourceId"));
        if(ref==null)throw new WorkerException("RESOURCE_UNAVAILABLE","TTS缺少固定工具资源");
        var resource=scope.boundResource(ref,Map.of("kind","tool","provider","spark-link","pluginId",p.get("pluginId"),
                "operationId",p.get("operationId"),"legacyAppId",p.get("appId"),"legacyVersion",version));
        String text=string(inputs.get("text")),vcn=string(inputs.get("vcn"));
        if(text==null||text.isEmpty()||vcn==null||vcn.isEmpty())throw new IllegalArgumentException("TTS text/vcn不能为空");
        Object raw=inputs.get("speed");int speed=50;
        if(raw instanceof Number n)speed=n.intValue();else if(raw instanceof String s)try{speed=Integer.parseInt(s);}catch(NumberFormatException ignored){}
        Map<String,Object> parameters=Map.of("resourceId",ref,"resourceVersion",resource.get("version"),"kind","tool","provider","spark-link",
                "resourceBindings",Map.of(),"legacyPayload",Map.of("ttsInputs",Map.of("text",text,"vcn",vcn,"speed",speed)));
        var result=scope.centerOperation(state.node().getId(),"read".equals(resource.get("effectClass"))?"tools.read":"tools.invoke",parameters);
        if(!"COMPLETED".equals(result.get("state"))||!(result.get("legacyResponse") instanceof Map<?,?> response))throw new IllegalStateException("中心语音操作未成功");
        var header=(Map<?,?>)response.get("header");
        if(!(header.get("code") instanceof Number code)||code.intValue()!=0)throw new IllegalStateException("中心语音返回失败");
        var payload=(Map<?,?>)response.get("payload");var body=(Map<?,?>)payload.get("text");
        Object decoded=JSON.parse((String)body.get("text"));
        if(!(decoded instanceof Map<?,?> output))throw new IllegalStateException("中心语音回执不是对象");
        var copy=new LinkedHashMap<>((Map<String,Object>)output);
        copy.put("sid",EngineContextHolder.get().getSid());
        return copy;
    }
    private static String string(Object value){return value==null?null:String.valueOf(value);}
}
