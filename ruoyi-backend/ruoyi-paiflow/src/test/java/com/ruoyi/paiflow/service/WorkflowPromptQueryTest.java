package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WorkflowPromptQueryTest {
 @Test void originalOneFileOneTextIsSingleInputButTwoTextsOrAnArrayAreMultiple(){
  assertFalse(flags(field("string","file"),field("string",null)).getBooleanValue("isMultiParams"));
  assertTrue(flags(field("string",null),field("string",null)).getBooleanValue("isMultiParams"));
  assertTrue(flags(field("array-string",null),field("string","file")).getBooleanValue("isMultiParams"));
 }
 @Test void modelClassificationUsesOriginalNodeIdentity(){var graph=JSONObject.of("nodes",JSONArray.of(JSONObject.of("id","node-start::start","data",JSONObject.of("outputs",new JSONArray())),JSONObject.of("id","spark-llm::model","data",new JSONObject())));assertTrue(WorkflowPromptQueryService.flags(graph.toJSONString()).getBooleanValue("isLLm"));}
 private static JSONObject flags(JSONObject... fields){return WorkflowPromptQueryService.flags(JSONObject.of("nodes",JSONArray.of(JSONObject.of("id","node-start::start","data",JSONObject.of("outputs",JSONArray.of((Object[])fields))))).toJSONString());}
 private static JSONObject field(String type,String file){return JSONObject.of("schema",JSONObject.of("type",type),"fileType",file);}
}
