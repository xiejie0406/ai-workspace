package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原CustomException和dsl_engine最终包装；输入必须来自准确操作终态而非Worker自报。 */
public final class PythonNodeFailureOutputs {
    private PythonNodeFailureOutputs() {}
    private static final JSONObject SOURCE=load();
    private static JSONObject load(){try(var in=PythonNodeFailureOutputs.class.getResourceAsStream("/paiflow/python-error-semantics.json")){if(in==null)throw new IllegalStateException("缺少原Python错误元数据");return JSON.parseObject(new String(in.readAllBytes(),StandardCharsets.UTF_8));}catch(java.io.IOException ex){throw new IllegalStateException("原Python错误元数据无法读取",ex);}}
    private static JSONObject inner(String name,String detail,String cause){var source=SOURCE.getJSONObject("codes").getJSONObject(name);if(source==null)throw error("原节点错误映射不存在",503);String message=source.getString("message");if(detail!=null&&!detail.isEmpty())message+="("+detail+")";return JSONObject.of("code",source.get("code"),"message",message,"cause",cause);}
    /** 正常NodeExecutionTemplate直接抛原CustomException，handler只读取code/message。 */
    public static JSONObject outputs(JSONObject inner){if(inner==null||!(inner.get("code") instanceof Number)||!(inner.get("message") instanceof String))throw error("没有可信原节点错误",403);return JSONObject.of("errorCode",inner.get("code"),"errorMessage",inner.get("message"));}
    public static JSONObject outer(JSONObject inner){
        if(inner==null||!(inner.get("code") instanceof Number)||!(inner.get("message") instanceof String message))throw error("缺少可重建的原节点错误",403);
        Object cause=inner.get("cause");if(cause!=null&&!(cause instanceof String))throw error("原节点错误原因无效",403);
        String rendered=inner.get("code")+": "+message+(cause==null?"":"("+cause+")");
        var base=SOURCE.getJSONObject("codes").getJSONObject("NODE_RUN_ERROR");
        return JSONObject.of("errorCode",base.get("code"),"errorMessage",base.getString("message")+"("+rendered+")");
    }
    /** 物理出口已停止但未返回合法原帧：适配层产生明确受控错误，禁止带供应商秘密或堆栈。 */
    public static JSONObject controlled(JSONObject node,String failureKind){
        if(failureKind==null||!List.of("transport","deadline").contains(failureKind))throw error("此失败类型没有已知原节点错误转换",403);
        String name=switch(ModelNodeSemantics.type(node)){
            case "spark-llm","extractor-parameter"->"LLM_NODE_EXECUTION_ERROR";
            case "decision-making"->"SPARK_REQUEST_ERROR";
            case "agent"->"AGENT_NODE_EXECUTION_ERROR";
            case "plugin"->"PLUGIN_NODE_EXECUTION_ERROR";
            case "knowledge-pro-base","knowledge-base"->"KNOWLEDGE_NODE_EXECUTION_ERROR";
            case "database"->"PG_SQL_NODE_EXECUTION_ERROR";
            case "ifly-code"->"CODE_EXECUTION_ERROR";
            case "flow"->"WORKFLOW_EXECUTION_ERROR";
            default->throw error("此节点没有原错误转换",403);
        };
        return inner(name,"",null);
    }
    public static JSONObject model(JSONObject node,String provider,List<JSONObject> frames,String failureKind){
        if("openai".equals(provider))for(var frame:frames){var choices=frame.getJSONArray("choices");if(choices!=null&&!choices.isEmpty()){Object finish=choices.getJSONObject(0).get("finish_reason");if(finish!=null&&!"stop".equals(finish))return inner("OPEN_AI_REQUEST_ERROR","",null);}}
        if("xinghuo".equals(provider))for(var frame:frames){var header=frame.getJSONObject("header");if(header!=null&&header.getIntValue("code")!=0){var mapping=SOURCE.getJSONObject("mappings").getJSONObject("sparkCode");String name=mapping.getString(String.valueOf(header.getIntValue("code")),mapping.getString("default"));return inner(name,"",ModelMessageSources.pythonJson(frame));}}
        try {CompletedModelOutputs.project(node,new JSONArray(frames));}
        catch(com.ruoyi.common.exception.ServiceException failure){
            if(!Integer.valueOf(403).equals(failure.getCode()))throw failure;
            String type=ModelNodeSemantics.type(node);
            if("extractor-parameter".equals(type))return inner("EXTRACT_EXECUTION_ERROR","",null);
            if("spark-llm".equals(type))return inner("LLM_NODE_EXECUTION_ERROR","",null);
            throw failure;
        }
        return controlled(node,failureKind);
    }
    public static JSONObject agent(List<JSONObject> frames){for(var frame:frames)if(AgentFramePolicy.failed(frame)){Object raw=frame.getOrDefault("message","");String detail=raw instanceof String s?s:ModelMessageSources.pythonString(raw,false);return inner("AGENT_NODE_EXECUTION_ERROR",detail,ModelMessageSources.pythonJson(frame));}throw error("Agent没有可重建的原错误帧",403);}
    public static JSONObject tool(){return inner("PLUGIN_NODE_EXECUTION_ERROR",null,null);}
    public static JSONObject code(String name,String detail,String cause){
        if(!java.util.Set.of("CODE_EXECUTION_ERROR","CODE_BUILD_ERROR","CODE_NODE_RESULT_TYPE_ERROR","CODE_EXECUTION_TIMEOUT_ERROR").contains(name))throw error("代码执行错误不属于原固定映射",403);return inner(name,detail,cause);
    }
    public static JSONObject flow(JSONObject frame){return inner("WORKFLOW_EXECUTION_ERROR",frame.getString("message",""),ModelMessageSources.pythonJson(frame));}
    public static JSONObject flowTimeout(double seconds){String detail="Flow node response timeout ("+ModelMessageSources.pythonJson(seconds)+"s)";return inner("WORKFLOW_EXECUTION_ERROR",detail,detail);}
    public static JSONObject variablePool(JSONObject node,JSONObject outputs,AgentStepReplayProcess compiler,java.time.Instant deadline){
        if(compiler==null)throw error("原变量池错误纯编译端口未装配",503);
        var result=compiler.compileNodeFailure(JSONObject.of("protocol","paiflow.node-failure-semantics.v1","node",node,"outputs",outputs),deadline);var failure=result.getJSONObject("failure");
        if(failure==null||failure.getIntValue("code")!=20601||!(failure.get("message") instanceof String message)||message.length()>262144)throw error("原变量池未证实同一固定输出失败",403);return failure;
    }
    /** 节点本地格式化/校验失败也来自已结束原帧；类型错误消息由原Python纯校验生成。 */
    public static JSONObject model(JSONObject node,String provider,List<JSONObject> frames,String failureKind,AgentStepReplayProcess compiler,java.time.Instant deadline){
        JSONObject projected;
        try {projected=CompletedModelOutputs.project(node,new JSONArray(frames));}
        catch(com.ruoyi.common.exception.ServiceException failed){if(!Integer.valueOf(403).equals(failed.getCode()))throw failed;return model(node,provider,frames,failureKind);}
        try {OriginalNodeOutputSchema.validate(node,projected);}
        catch(com.ruoyi.common.exception.ServiceException invalid){
            if(!Integer.valueOf(403).equals(invalid.getCode()))throw invalid;
            if(compiler==null)throw error("原变量池错误纯编译端口未装配",503);
            var result=compiler.compileNodeFailure(JSONObject.of("protocol","paiflow.node-failure-semantics.v1","node",node,"outputs",projected),deadline);
            var failure=result.getJSONObject("failure");
            if(failure==null||failure.getIntValue("code")!=20601||!(failure.get("message") instanceof String message)||message.length()>262144)throw error("原变量池未证实同一固定输出失败",403);
            return failure;
        }
        return model(node,provider,frames,failureKind);
    }
}
