package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class SandboxCodeSemanticsTest {
 JSONObject node(){return JSONObject.of("data",JSONObject.of("nodeParam",JSONObject.of("code","# def main(wrong):\ndef main(value: str):\n    return {'answer': value}"),"outputs",JSONArray.of(JSONObject.of("name","answer","schema",JSONObject.of("type","string")))));}
 @Test void originalRetryDefaultsAreSixtyAndOnlyExplicitFalseyValueFallsBackToTen(){var n=node();assertEquals(60,SandboxCodeSemantics.timeout(n));n.getJSONObject("data").put("retryConfig",new JSONObject());assertEquals(60,SandboxCodeSemantics.timeout(n));n.getJSONObject("data").getJSONObject("retryConfig").put("timeout",0);assertEquals(10,SandboxCodeSemantics.timeout(n));n.getJSONObject("data").getJSONObject("retryConfig").put("timeout",1.9);assertEquals(1,SandboxCodeSemantics.timeout(n));n.getJSONObject("data").getJSONObject("retryConfig").put("timeout",null);assertThrows(RuntimeException.class,()->SandboxCodeSemantics.timeout(n));}
 @Test void originalMainSignatureAndPythonStringQuotingArePreserved(){var n=node();assertEquals(List.of("value"),SandboxCodeSemantics.parameters(SandboxCodeSemantics.source(n)));String runner=SandboxCodeSemantics.runner(n,Map.of("value","引号'与换行\n中文"));assertTrue(runner.contains("output = main(**{'value': \"引号'与换行\\n中文\"})"));assertFalse(runner.contains("{{inputs}}"));assertThrows(RuntimeException.class,()->SandboxCodeSemantics.parameters("def main(): pass"));}
 @Test void originalNonJsonFirstOutputFallbackAndMissingVariableFallbackAreKept(){var n=node();assertEquals("plain",SandboxCodeSemantics.output(n,Map.of(),"plain").get("answer"));assertEquals("from-input",SandboxCodeSemantics.output(n,Map.of("answer","from-input"),"{}").get("answer"));assertThrows(RuntimeException.class,()->SandboxCodeSemantics.output(n,Map.of(),"{\"answer\":1}"));}
 @Test void PythonBoolCountsAsIntegerButJsonNullIsNotString(){var n=node();n.getJSONObject("data").getJSONArray("outputs").getJSONObject(0).getJSONObject("schema").put("type","integer");assertEquals(true,SandboxCodeSemantics.output(n,Map.of(),"{\"answer\":true}").get("answer"));assertThrows(RuntimeException.class,()->SandboxCodeSemantics.output(n,Map.of(),"{\"answer\":null}"));}
}
