package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ApiKeyMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class LegacyApiPublicationTest {
 @Test void originalCreateDelegatesOnlyExactSelectedPreparationToSamePublicationService(){var f=new Fixture();var body=body();when(f.preparations.detail(body.getString("preparationId"))).thenReturn(prepared());when(f.publications.execute(eq(3L),eq("42"),any())).thenReturn(JSONObject.of("state","ACTIVE","channel","API"));assertEquals("ACTIVE",f.service.publish("42",body).get("state"));var request=org.mockito.ArgumentCaptor.forClass(JSONObject.class);verify(f.publications).execute(eq(3L),eq("42"),request.capture());assertEquals(body.get("preparationId"),request.getValue().getJSONObject("publishData").get("preparationId"));assertTrue(request.getValue().getJSONObject("publishData").getBooleanValue("enableAuth"));verifyNoInteractions(f.apps,f.api);}
 @Test void wrongApplicationOrMissingPriorVersionCannotPublish(){var f=new Fixture();assertThrows(RuntimeException.class,()->f.service.publish("42",JSONObject.of("botId",3,"appId","app-one")));var body=body();var prepared=prepared();prepared.put("applicationId","another-app");when(f.preparations.detail(body.getString("preparationId"))).thenReturn(prepared);assertThrows(RuntimeException.class,()->f.service.publish("42",body));verifyNoInteractions(f.publications);}
 @Test void readProjectsActualApiRegistrationAndNeverTenantKeyOrSecret(){var f=new Fixture();when(f.publications.detail(3,"42")).thenReturn(JSONObject.of("botName","Actual"));when(f.publications.prepare(3,"42","API")).thenReturn(JSONObject.of("data",JSONObject.of("preparations",new JSONArray())));when(f.apps.legacyList("42")).thenReturn(List.of(JSONObject.of("id","app-one","botId",3L,"name","Current app","state","READY","workflowVersionId",55L,"revision",2L)));when(f.api.publication("app-one")).thenReturn(Map.of("workflowVersionId",55L,"applicationRevision",2L));var view=f.service.info(3,"42");assertEquals("ACTIVE",view.get("state"));assertEquals("/paiflow/public/applications/app-one/invoke",view.get("serviceUrl"));assertNull(view.get("appKey"));assertNull(view.get("appSecret"));assertEquals("X-PaiFlow-API-Key",view.get("authType"));}
 static JSONObject body(){return JSONObject.of("botId",3,"appId","app-one","preparationId","12345678-1234-1234-1234-123456789012","applicationRevision",2L,"workflowVersionId",55L);}
 static JSONObject prepared(){return JSONObject.of("agentId",3L,"applicationId","app-one","channel","API","applicationRevision",2L,"workflowVersionId",55L);}
 static class Fixture{final PublicationManagementService publications=mock(PublicationManagementService.class);final ApplicationService apps=mock(ApplicationService.class);final PublicationPreparationService preparations=mock(PublicationPreparationService.class);final ApiKeyMapper api=mock(ApiKeyMapper.class);final LegacyApiPublicationService service=new LegacyApiPublicationService(publications,apps,preparations,api);}
}
