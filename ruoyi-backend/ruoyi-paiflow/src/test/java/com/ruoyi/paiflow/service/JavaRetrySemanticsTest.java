package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JavaRetrySemanticsTest {
 @Test void optionalCustomOutputStaysNullForOriginalFailureBranch(){var result=JavaRetrySemantics.fallback(node(JSONObject.of("errorStrategy",2)));assertTrue(result.containsKey("errorOutputs"));assertNull(result.get("errorOutputs"));assertTrue(result.getJSONObject("outputs").isEmpty());}
 private JSONObject node(JSONObject retry){return JSONObject.of("id","spark-llm::n","data",JSONObject.of("retryConfig",retry));}
 @Test void absentConfigurationDoesNotInventPythonTimeout(){var n=node(null);var p=JavaRetrySemantics.config(n);assertFalse(p.enabled());assertEquals(0,p.timeoutSeconds());assertEquals(0,JavaRetrySemantics.timeoutMillis(n));}
 @Test void disabledRetryKeepsOriginalTimeoutAndFallback(){var n=node(JSONObject.of("shouldRetry",false,"maxRetries",5,"timeout",0.125,"errorStrategy",1,"customOutput",JSONObject.of("answer","default")));var p=JavaRetrySemantics.config(n);assertTrue(p.enabled());assertEquals(0,p.maxRetries());assertEquals(125,JavaRetrySemantics.timeoutMillis(n));assertEquals("ERR_CODE_MSG",JavaRetrySemantics.fallback(n).getString("status"));assertEquals("default",JavaRetrySemantics.fallback(n).getJSONObject("outputs").get("answer"));}
 @Test void originalThreeBackoffsUseFloatMillisAndRetryOrdinal(){var r=JSONObject.of("shouldRetry",true,"maxRetries",3,"retryInterval",0.125);var n=node(r);assertEquals(125,JavaRetrySemantics.backoffMillis(n,3));r.put("retryStrategy",1);assertEquals(375,JavaRetrySemantics.backoffMillis(n,3));r.put("retryStrategy",2);assertEquals(500,JavaRetrySemantics.backoffMillis(n,3));}
 @Test void errorBranchHasErrorOutputsButNeverWritesCustomIntoNormalPool(){var n=node(JSONObject.of("errorStrategy",2,"customOutput",JSONObject.of("answer","err")));var out=JavaRetrySemantics.fallback(n);assertEquals("failure",out.get("route"));assertTrue(out.getJSONObject("outputs").isEmpty());assertEquals("err",out.getJSONObject("errorOutputs").get("answer"));}
 @Test void malformedOrUnboundedWaitingCannotBecomeApprovedRetry(){assertThrows(RuntimeException.class,()->JavaRetrySemantics.config(node(JSONObject.of("maxRetries",-1))));assertThrows(RuntimeException.class,()->JavaRetrySemantics.config(node(JSONObject.of("errorStrategy",1))));assertThrows(RuntimeException.class,()->JavaRetrySemantics.backoffMillis(node(JSONObject.of("retryInterval",1,"retryStrategy",2)),1024));}
 @Test void workerFailureWithoutPhysicalProofNeverAuthorizesAnotherAttempt(){var p=JavaRetrySemantics.config(node(JSONObject.of("shouldRetry",true,"maxRetries",1)));assertThrows(RuntimeException.class,()->NodeAttemptLedger.requireNext(p,1,java.util.List.of(new NodeAttemptLedger.Fact(0,"op","FAILED",false,null,false))));assertDoesNotThrow(()->NodeAttemptLedger.requireNext(p,1,java.util.List.of(new NodeAttemptLedger.Fact(0,"op","FAILED",true,"proof",false))));}
}
