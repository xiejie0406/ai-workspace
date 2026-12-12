package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OriginalNodeOutputSchemaTest {
 @Test void agreesWithTenActualOriginalCnValidatorSamplesWithoutMutation()throws Exception{JSONObject golden;try(var input=getClass().getResourceAsStream("/fixtures/original-variable-pool-schema.json")){golden=JSON.parseObject(new String(input.readAllBytes(),StandardCharsets.UTF_8));}for(Object raw:golden.getJSONArray("samples")){var sample=(JSONObject)raw;var schema=sample.getJSONObject("schema");var field=JSONObject.of("name","answer","schema",schema.getJSONObject("properties").get("answer"),"required",schema.containsKey("required"));var node=JSONObject.of("data",JSONObject.of("outputs",JSONArray.of(field)));var value=sample.getJSONObject("value");String before=value.toJSONString(JSONWriter.Feature.WriteMapNullValue);if(sample.getBooleanValue("valid"))assertDoesNotThrow(()->OriginalNodeOutputSchema.validate(node,value),sample.toJSONString());else assertEquals(403,assertThrows(com.ruoyi.common.exception.ServiceException.class,()->OriginalNodeOutputSchema.validate(node,value),sample.toJSONString()).getCode());assertEquals(before,value.toJSONString(JSONWriter.Feature.WriteMapNullValue));}}
 @Test void aStopFlagWithoutClosedStateAndPreciseProofIsNotAStopReceipt(){var row=new java.util.LinkedHashMap<String,Object>();row.put("stopConfirmed",1);row.put("state","COMPLETED");assertFalse(RpaWorkerOperationService.stopped(row));row.put("stopProofId","finish:"+"1".repeat(64));assertTrue(RpaWorkerOperationService.stopped(row));row.put("state","EFFECT_UNKNOWN");assertFalse(RpaWorkerOperationService.stopped(row));}

}
