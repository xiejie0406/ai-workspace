package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.AgentStepMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AgentStepModelBudgetTest {
 @Test void sameRunOrdinaryAndAgentReservationsShareExactOutputAndMessageByteBudget(){var mapper=mock(AgentStepMapper.class);var options=JSONObject.of("temperature",1.0,"maxTokens",32,"topK",3,"patchId",new JSONArray(),"respFormat",0,"searchDisable",true,"extraParams",new JSONObject());var messages=JSONArray.of(JSONObject.of("role","user","content","真实动态提示"));var parameters=JSONObject.of("provider","openai","modelName","fixed","mode","chat","messages",messages,"options",options);var profile=new AgentRuntimeProperties.Profile();profile.setAgentModelOptions(options);var request=JSONObject.of("model","fixed","messages",messages,"stream",true);when(mapper.modelReservations("run","model")).thenReturn(List.of(Map.of("parametersJson",parameters.toJSONString(),"engine","python"),Map.of("requestJson",request.toJSONString(),"profileJson",JSON.toJSONString(profile),"engine","python")));long expected=2*ManagedModelInvocationPolicy.reservation(parameters,"python",null);assertEquals(expected,new AgentStepModelBudget(mapper).reserved("run","model","openai",null));assertTrue(expected>64);}
}
