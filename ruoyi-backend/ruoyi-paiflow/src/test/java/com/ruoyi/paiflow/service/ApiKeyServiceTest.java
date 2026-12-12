package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ApiKeyRecord;
import com.ruoyi.paiflow.domain.ApplicationRecord;
import com.ruoyi.paiflow.domain.PublicationPreparationRecord;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.Date;
import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ApiKeyServiceTest {
    private final ApiKeyMapper mapper=mock(ApiKeyMapper.class);private final ApplicationMapper applications=mock(ApplicationMapper.class);
    private final ApplicationService apps=mock(ApplicationService.class);private final ResourceAccessService access=mock(ResourceAccessService.class);
    private final PublicationPreparationService prepService=mock(PublicationPreparationService.class);private final PublicationPreparationMapper preparations=mock(PublicationPreparationMapper.class);
    private ApiKeyService service(){return new ApiKeyService(mapper,applications,apps,prepService,preparations,access,mock(DefaultPersonalSpaceService.class));}
    private ApiKeyRecord key(String token){var row=new ApiKeyRecord();row.setId("key");row.setSpaceId(3L);row.setOwnerUserId(42L);row.setState("ACTIVE");row.setTokenHash(ApiKeyService.hash(token));row.setTokenPrefix(token.substring(0,12));row.setRequestLimit(1L);row.setUsedRequests(0L);row.setWindowSeconds(86400L);row.setWindowStartedAt(new Date());return row;}
    @Test void createsHighEntropyOpaqueTokensAndDoesNotReturnHashOrSecretInViews(){String a=ApiKeyService.token(),b=ApiKeyService.token();assertTrue(a.matches("pf_[A-Za-z0-9_-]{43}"));assertNotEquals(a,b);var row=key(a);String view=ApiKeyService.view(row).toJSONString();assertFalse(view.contains(a));assertFalse(view.contains(row.getTokenHash()));assertEquals(64,ApiKeyService.hash(a).length());}
    @Test void invalidTokenShapeIsRejectedBeforeQuery(){assertThrows(ServiceException.class,()->service().authenticate("arbitrary-platform-bearer"));verifyNoInteractions(mapper);}
    @Test void revokedAndExpiredTokensCannotAuthenticate(){String token=ApiKeyService.token();var row=key(token);when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);row.setState("REVOKED");assertThrows(ServiceException.class,()->service().authenticate(token));row.setState("ACTIVE");row.setExpiresAt(new Date(1));assertThrows(ServiceException.class,()->service().authenticate(token));}
    private String ready(){String token=ApiKeyService.token();var row=key(token);when(mapper.byHash(ApiKeyService.hash(token))).thenReturn(row);when(mapper.lock("key")).thenReturn(row);when(access.requirePermission("paiflow:application:run")).thenReturn(42L);
        // Mockito对Map返回类型默认给空Map，真实MyBatis无记录返回null；明确模拟未预留。
        when(mapper.request(anyString(),anyString())).thenReturn(null);
        var app=new ApplicationRecord();app.setId("app");app.setSpaceId(3L);app.setOwnerUserId(42L);app.setState("READY");app.setDeleted(0);app.setWorkflowVersionId(8L);app.setRevision(2L);when(applications.lock("app")).thenReturn(app);when(applications.find("app")).thenReturn(app);when(mapper.bound("key","app",8)).thenReturn(true);when(mapper.consumePublication(eq("app"),any(),any())).thenReturn(1);return token;}
    @Test void ioDescriptionOnlyAllowsOneFormallyPublishedFixedAppAndDoesNotChargeOrCreateRun(){String token=ready();when(mapper.applications("key")).thenReturn(List.of("app"));when(mapper.publication("app")).thenReturn(Map.of("workflowVersionId",8L,"applicationRevision",2L));assertEquals("app",service().authorizedDescription(token).getId());verify(mapper,never()).consume(anyString(),any());verify(mapper,never()).consumePublication(anyString(),any(),any());verifyNoInteractions(apps);when(mapper.applications("key")).thenReturn(List.of("app","other"));assertThrows(ServiceException.class,()->service().authorizedDescription(token));}
    @Test void ioDescriptionRejectsReadyButUnpublishedOrWrongPinnedVersion(){String token=ready();when(mapper.applications("key")).thenReturn(List.of("app"));assertThrows(ServiceException.class,()->service().authorizedDescription(token));when(mapper.publication("app")).thenReturn(Map.of("workflowVersionId",9L,"applicationRevision",2L));assertThrows(ServiceException.class,()->service().authorizedDescription(token));verifyNoInteractions(apps);}
    @Test void readyApplicationAndPreparationDoNotSubstituteForFormalPublication(){String token=ready();assertThrows(ServiceException.class,()->service().invoke(token,"app","request_123",new JSONObject(),30));verify(mapper,never()).consume(anyString(),any());verifyNoInteractions(apps);}
    @Test void keyCannotCallDifferentFixedVersion(){String token=ready();when(mapper.bound("key","app",8)).thenReturn(false);assertThrows(ServiceException.class,()->service().invoke(token,"app","request_123",new JSONObject(),30));verifyNoInteractions(apps);}
    @Test void exhaustedQuotaRefusesRunCreation(){String token=ready();when(mapper.publication("app")).thenReturn(Map.of("workflowVersionId",8L,"applicationRevision",2L));when(mapper.consume(eq("key"),any())).thenReturn(0);assertThrows(ServiceException.class,()->service().invoke(token,"app","request_123",new JSONObject(),30));verifyNoInteractions(apps);}
    @Test void sameRequestReplaysWithoutChargingAgainAndChangedInputIsRejected(){
        String token=ready();when(mapper.publication("app")).thenReturn(Map.of("workflowVersionId",8L,"applicationRevision",2L));when(mapper.consume(eq("key"),any())).thenReturn(1);var run=mock(RunService.View.class);when(run.runId()).thenReturn("run");when(apps.invoke(eq("app"),eq(2L),any(),anyString(),eq(30))).thenReturn(run);when(mapper.link(eq("key"),eq("app"),eq("request_123"),anyString(),eq("run"))).thenReturn(1);
        var service=service();var input=JSONObject.of("question","hello");service.invoke(token,"app","request_123",input,30);
        String hash=RunJsonBoundary.hashFull(JSONObject.of("applicationId","app","input",input,"timeout",30,"workflowVersionId",8L));when(mapper.request("key","request_123")).thenReturn(Map.of("requestHash",hash,"runId","run"));service.invoke(token,"app","request_123",input,30);verify(mapper,times(1)).consume(eq("key"),any());verify(mapper,times(1)).consumePublication(eq("app"),any(),any());assertThrows(ServiceException.class,()->service.invoke(token,"app","request_123",JSONObject.of("question","changed"),30));
    }
    @Test void exhaustedApplicationMinuteBudgetDoesNotCreateRun(){String token=ready();when(mapper.publication("app")).thenReturn(Map.of("workflowVersionId",8L,"applicationRevision",2L));when(mapper.consume(eq("key"),any())).thenReturn(1);when(mapper.consumePublication(eq("app"),any(),any())).thenReturn(0);assertThrows(ServiceException.class,()->service().invoke(token,"app","request_123",new JSONObject(),30));verifyNoInteractions(apps);}
    @Test void appChangingWhileWaitingForBindLockDoesNotBindStaleVersion(){
        String token=ApiKeyService.token();var key=key(token);key.setRevision(0L);when(mapper.find("key")).thenReturn(key);when(access.requirePermission("paiflow:application:edit")).thenReturn(42L);
        when(apps.detail("app")).thenReturn(JSONObject.of("spaceId",3L,"ownerUserId",42L,"state","READY","workflowVersionId",8L,"revision",2L));
        var current=new ApplicationRecord();current.setId("app");current.setSpaceId(3L);current.setOwnerUserId(42L);current.setState("READY");current.setDeleted(0);current.setWorkflowVersionId(9L);current.setRevision(3L);when(applications.lock("app")).thenReturn(current);
        assertThrows(ServiceException.class,()->service().bind("key","app",0));verify(mapper,never()).bind(anyString(),anyString(),anyLong());
    }
    @Test void resourcesRevokedAfterPreparationPreventFormalApiPublication(){
        when(prepService.detail("prepare")).thenReturn(JSONObject.of("spaceId",3L,"applicationId","app"));when(access.requirePermission("paiflow:publication:create")).thenReturn(42L);
        var prep=new PublicationPreparationRecord();prep.setChannel("API");prep.setState("PENDING");prep.setOwnerUserId(42L);prep.setApplicationRevision(2L);prep.setWorkflowVersionId(8L);prep.setDebugRunId("debug");when(preparations.lock("prepare")).thenReturn(prep);
        var app=new ApplicationRecord();app.setId("app");app.setSpaceId(3L);app.setDeleted(0);app.setState("READY");app.setRevision(2L);app.setWorkflowVersionId(8L);app.setEngineProfile("python");when(applications.lock("app")).thenReturn(app);
        var records=mock(RunMapper.class);var debug=new RunRecord();debug.setState("COMPLETED");debug.setOwnerUserId(42L);debug.setSpaceId(3L);debug.setAssignmentJson("{\"input\":{\"question\":\"hello\"}}");when(records.find("debug")).thenReturn(debug);
        var preflight=mock(RunService.class);doThrow(new ServiceException("model disabled",403)).when(preflight).preflightPublication(eq(8L),eq("python"),any());var service=service();service.useReadiness(new PublicationReadinessService(preflight,records));
        assertThrows(ServiceException.class,()->service.publish("prepare"));verify(mapper,never()).publish(anyString(),anyString(),anyLong(),anyLong(),anyLong(),anyInt(),any());
    }
}
