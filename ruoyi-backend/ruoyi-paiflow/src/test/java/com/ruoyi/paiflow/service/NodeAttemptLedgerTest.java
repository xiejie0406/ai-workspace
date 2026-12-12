package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NodeAttemptLedgerTest {
    private static NodeRetryPolicy.Config config(boolean stream,int max,int strategy){return new NodeRetryPolicy.Config(true,max,60,strategy,JSONObject.of("answer","fixed"),stream);}
    private static NodeAttemptLedger.Fact fact(int ordinal,String state,boolean stopped,boolean token){return new NodeAttemptLedger.Fact(ordinal,"operation-"+ordinal,state,stopped,stopped?"actual-proof":null,token);}
    @Test void onlyConsecutiveStoppedFailuresAuthorizeAnotherAttempt(){
        var c=config(false,2,1);assertDoesNotThrow(()->NodeAttemptLedger.requireNext(c,0,List.of()));
        assertDoesNotThrow(()->NodeAttemptLedger.requireNext(c,2,List.of(fact(0,"FAILED",true,false),fact(1,"CANCELLED",true,false))));
        for(String state:List.of("PREPARED","RUNNING","EFFECT_UNKNOWN","COMPLETED"))assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(c,1,List.of(fact(0,state,true,false))),state);
        assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(c,1,List.of(fact(0,"FAILED",false,false))));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(c,2,List.of(fact(1,"FAILED",true,false))));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(c,1,List.of(fact(0,"FAILED",true,false),fact(0,"FAILED",true,false))));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(c,3,List.of()));
    }
    @Test void streamFirstTokenStopsBothRetryAndFallback(){
        assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(config(true,1,1),1,List.of(fact(0,"FAILED",true,true))));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.finalFailure(config(true,0,1),List.of(fact(0,"FAILED",true,true))));
        assertDoesNotThrow(()->NodeAttemptLedger.requireNext(config(false,1,1),1,List.of(fact(0,"FAILED",true,true))));
    }
    @Test void fallbackRequiresLastKnownFailureAndActualFixedStrategy(){
        var facts=List.of(fact(0,"FAILED",true,false),fact(1,"FAILED",true,false));
        assertEquals("operation-1",NodeAttemptLedger.finalFailure(config(false,1,1),facts).operationId());
        assertEquals("operation-1",NodeAttemptLedger.finalFailure(config(false,1,2),facts).operationId());
        assertThrows(ServiceException.class,()->NodeAttemptLedger.finalFailure(config(false,2,1),facts));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.finalFailure(config(false,1,0),facts));
        assertThrows(ServiceException.class,()->NodeAttemptLedger.finalFailure(config(false,1,1),List.of(fact(0,"FAILED",true,false),fact(1,"EFFECT_UNKNOWN",false,false))));
    }
    @Test void originalPythonTypeEligibilityAndFirstRequestBytesStayStable(){
        for(String type:List.of("spark-llm","agent","knowledge-pro-base","flow","database","plugin","ifly-code","decision-making","knowledge-base","extractor-parameter"))assertTrue(NodeRetryPolicy.python(node(type)).enabled(),type);
        for(String type:List.of("rpa","iteration","iteration-start","iteration-end","question-answer","text-joiner"))assertFalse(NodeRetryPolicy.python(node(type)).enabled(),type);
        var body=JSONObject.of("nodeId","plugin::1");String before=body.toJSONString();NodeRetryPolicy.bind(body,0);assertEquals(before,body.toJSONString());NodeRetryPolicy.bind(body,1);assertEquals(1,body.getIntValue("nodeAttempt"));
        for(Object invalid:List.of(-1,0.5,"1",true))assertThrows(ServiceException.class,()->NodeRetryPolicy.ordinal(invalid));
    }
    @Test void controlRejectionCannotBecomeRetryOrFixedOutputEvenWithNotDispatchedProof(){
        for(String kind:List.of("authorization","budget","lease","cancel","cancelled","protocol","other","")){
            var fact=new NodeAttemptLedger.Fact(0,"operation-0","FAILED",true,"not-dispatched",false,kind);
            assertThrows(ServiceException.class,()->NodeAttemptLedger.requireNext(config(false,1,1),1,List.of(fact)),kind);
            assertThrows(ServiceException.class,()->NodeAttemptLedger.finalFailure(config(false,0,1),List.of(fact)),kind);
        }
    }
    private static JSONObject node(String type){return JSONObject.of("id",type+"::1","data",JSONObject.of("retryConfig",JSONObject.of("shouldRetry",true,"maxRetries",1)));}
}
