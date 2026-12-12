package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PythonNodeFailureOutputsTest {
    private static JSONObject node(String type){return JSONObject.of("id",type+"::test");}
    @Test void actualProviderErrorKeepsOriginalInnerCodeAndMessage(){
        var length=JSONObject.of("choices",JSONArray.of(JSONObject.of("finish_reason","length","delta",JSONObject.of("content","partial"))));
        var inner=PythonNodeFailureOutputs.model(node("spark-llm"),"openai",List.of(length),"provider");
        assertEquals(20380,inner.getIntValue("code"));assertEquals("External large model request failed",inner.get("message"));
        var outputs=PythonNodeFailureOutputs.outputs(inner);assertEquals(20380,outputs.getIntValue("errorCode"));assertEquals(inner.get("message"),outputs.get("errorMessage"));
        var spark=JSONObject.of("header",JSONObject.of("code",10005,"status",2));
        var converted=PythonNodeFailureOutputs.model(node("spark-llm"),"xinghuo",List.of(spark),"provider");
        assertEquals(20355,converted.getIntValue("code"));assertEquals("Model request user parameter value error",converted.get("message"));assertEquals(ModelMessageSources.pythonJson(spark),converted.get("cause"));
    }
    @Test void agentUsesOriginalCustomExceptionMessageAndControlledFailuresNeverExposeTransportMaterial(){
        var error=JSONObject.of("code",17,"message","原服务拒绝");var inner=PythonNodeFailureOutputs.agent(List.of(error));
        assertEquals(23700,inner.getIntValue("code"));assertEquals("Agent node execution failed(原服务拒绝)",inner.get("message"));
        var controlled=PythonNodeFailureOutputs.controlled(node("agent"),"transport");assertEquals(23700,controlled.getIntValue("code"));assertNull(controlled.get("cause"));
        for(String kind:List.of("authorization","protocol","budget","provider","EFFECT_UNKNOWN"))assertThrows(ServiceException.class,()->PythonNodeFailureOutputs.controlled(node("agent"),kind));
        assertThrows(ServiceException.class,()->PythonNodeFailureOutputs.controlled(node("agent"),null));
    }
    @Test void generatedErrorMetadataStillMatchesThePreservedPythonSource() throws Exception {
        JSONObject record;try(var in=getClass().getResourceAsStream("/paiflow/python-error-semantics.json")){assertNotNull(in);record=JSON.parseObject(new String(in.readAllBytes(),StandardCharsets.UTF_8));}
        for(var entry:record.getJSONObject("sourceHashes").entrySet()){
            var file=Path.of("..","..","python","paiflow-runtime","workflow","exception","errors",entry.getKey());
            assertEquals(entry.getValue(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))),entry.getKey());
        }
    }
    @Test void providerSuccessWithActualExtractorJsonFailureKeepsOriginal21900(){
        var node=JSONObject.of("id","extractor-parameter::test","data",JSONObject.of("nodeParam",JSONObject.of("source","xinghuo","reasonMode",0),"outputs",JSONArray.of(JSONObject.of("name","answer","schema",JSONObject.of("type","string")))));
        var frame=JSONObject.of("header",JSONObject.of("code",0,"status",2,"sid","valid-2"),"payload",JSONObject.of("choices",JSONObject.of("text",JSONArray.of(JSONObject.of("function_call",JSONObject.of("name","extract","arguments","invalid-json"))))));
        var inner=PythonNodeFailureOutputs.model(node,"xinghuo",List.of(frame),null);
        assertEquals(21900,inner.getIntValue("code"));assertEquals("Parameter extraction failed",inner.get("message"));
        assertEquals(21900,PythonNodeFailureOutputs.outputs(inner).getIntValue("errorCode"));
    }
}
