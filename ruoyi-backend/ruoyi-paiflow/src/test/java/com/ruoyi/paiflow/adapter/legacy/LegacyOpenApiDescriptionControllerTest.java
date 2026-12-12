package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.service.*;
import java.util.*;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class LegacyOpenApiDescriptionControllerTest {
    @Test void platformBearerCannotSubstituteForExplicitRestrictedApiKey()throws Exception{var keys=mock(ApiKeyService.class);var identities=mock(PlatformExecutionIdentity.class);when(keys.authenticate(null)).thenThrow(new ServiceException("调用密钥无效",401));var mvc=MockMvcBuilders.standaloneSetup(new LegacyOpenApiDescriptionController(keys,identities,mock(WorkflowService.class))).build();mvc.perform(get("/paiflow/legacy/open-api/workflow-io-info-list").header("Authorization","Bearer platform-user-token")).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));verifyNoInteractions(identities);}
    @Test @SuppressWarnings("unchecked") void onlyFixedAppIoMetadataIsReturnedAndArbitraryAppSelectorDoesNotWidenKey()throws Exception{
        var keys=mock(ApiKeyService.class);var identities=mock(PlatformExecutionIdentity.class);var workflows=mock(WorkflowService.class);var key=new ApiKeyRecord();key.setOwnerUserId(42L);when(keys.authenticate("fixture-key")).thenReturn(key);when(identities.asUser(eq(42L),any())).thenAnswer(call->((Supplier<?>)call.getArgument(1)).get());var app=new ApplicationRecord();app.setId("fixed-app");app.setWorkflowId(9L);app.setWorkflowVersionId(5L);app.setSpaceId(3L);app.setRevision(2L);app.setName("App");when(keys.authorizedDescription("fixture-key")).thenReturn(app);
        var graph=JSONObject.of("nodes",new JSONArray(List.of(JSONObject.of("id","node-start::s","data",JSONObject.of("outputs",new JSONArray(List.of(JSONObject.of("name","question","schema",JSONObject.of("type","string","value","must-not-disclose-default")))))),JSONObject.of("id","node-end::e","data",JSONObject.of("nodeParam",JSONObject.of("outputMode",1))))));when(workflows.versionDetail(5)).thenReturn(JSONObject.of("workflowId",9L,"spaceId",3L,"data",graph.toJSONString(),"description","description"));var mvc=MockMvcBuilders.standaloneSetup(new LegacyOpenApiDescriptionController(keys,identities,workflows)).build();mvc.perform(get("/paiflow/legacy/open-api/workflow-io-info-list?applicationId=other").header("X-PaiFlow-API-Key","fixture-key")).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].applicationId").value("fixed-app")).andExpect(jsonPath("$.data[0].inputs[0].name").value("question")).andExpect(jsonPath("$.data[0].uid").doesNotExist()).andExpect(jsonPath("$.data[0].data").doesNotExist()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("must-not-disclose-default"))));verify(keys,times(2)).authorizedDescription("fixture-key");
    }
}
