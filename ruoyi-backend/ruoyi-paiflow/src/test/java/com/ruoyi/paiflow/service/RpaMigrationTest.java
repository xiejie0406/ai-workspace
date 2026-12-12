package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.secret.ManagedSecretService;
import java.time.LocalDateTime;
import java.util.List;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RpaMigrationTest {
    @Test void originalVarTypeIsCaseSensitiveAndFallsBackToString(){
        for(String code:List.of("Str","PATH","DIRPATH","Date","Password","Unknown","int",""))assertEquals("string",RpaParameterTypes.jsonType(code));
        assertEquals("integer",RpaParameterTypes.jsonType("Int"));assertEquals("number",RpaParameterTypes.jsonType("Float"));assertEquals("string",RpaParameterTypes.jsonType(null));
    }
    @Test void readsAllPagesFromFixedDirectoryAndKeepsOriginalParameterProjection() throws Exception {
        try(var server=new MockWebServer()){
            server.enqueue(new MockResponse().setBody("{\"code\":\"0000\",\"data\":{\"total\":2,\"records\":[{\"project_id\":\"one\",\"parameters\":[{\"varType\":\"Int\"}]}]}}"));
            server.enqueue(new MockResponse().setBody("{\"code\":\"0000\",\"data\":{\"total\":2,\"records\":[{\"project_id\":\"two\",\"parameters\":[{\"varType\":\"Float\"}]}]}}"));
            var p=profile(server);var result=directory().list(p);assertEquals(2,result.size());
            assertEquals("integer",result.getJSONObject(0).getJSONArray("parameters").getJSONObject(0).get("type"));
            assertEquals("number",result.getJSONObject(1).getJSONArray("parameters").getJSONObject(0).get("type"));
            var first=server.takeRequest();assertEquals("Bearer migration-test-token",first.getHeader("Authorization"));
            assertEquals("/api/rpa-openapi/workflows/get?pageNo=1&pageSize=100",first.getPath());
            assertTrue(server.takeRequest().getPath().contains("pageNo=2"));assertEquals(2,server.getRequestCount());
        }
    }
    @Test void encodedCredentialEchoIsRejectedAfterParsing() throws Exception {
        try(var server=new MockWebServer()){
            server.enqueue(new MockResponse().setBody("{\"code\":\"0000\",\"data\":{\"records\":[{\"name\":\"migration-test-\\u0074oken\"}]}}"));
            var ex=assertThrows(ServiceException.class,()->directory().list(profile(server)));assertFalse(ex.getMessage().contains("migration-test-token"));
        }
    }
    @Test void providerMissingDataAndRedirectAreNotEmptySuccess() throws Exception {
        try(var server=new MockWebServer()){
            server.enqueue(new MockResponse().setBody("{\"code\":\"0000\"}"));
            assertThrows(ServiceException.class,()->directory().list(profile(server)));
            server.enqueue(new MockResponse().setResponseCode(302).setHeader("Location","https://example.invalid"));
            assertThrows(ServiceException.class,()->directory().list(profile(server)));assertEquals(2,server.getRequestCount());
        }
    }
    @Test void referenceGuardFindsNestedRpaAndIgnoresOtherNodes(){
        String nested="{\"nodes\":[{\"id\":\"iteration::one\",\"data\":{\"nodeParam\":{\"graph\":{\"nodes\":[{\"id\":\"rpa::two\",\"data\":{\"nodeParam\":{\"assistantId\":42}}}]}}}}]}";
        assertTrue(RpaResourceService.referenced(nested,42));assertFalse(RpaResourceService.referenced(nested,43));
        assertFalse(RpaResourceService.referenced("{\"nodes\":[{\"id\":\"http::two\",\"data\":{\"nodeParam\":{\"assistantId\":42}}}]}",42));
        assertTrue(RpaResourceService.referenced(JSONObject.of("nodes",JSONArray.of(JSONObject.of("id","rpa::one","data",JSONObject.of("nodeParam","{\"assistantId\":42}")))).toJSONString(),42));
        assertThrows(ServiceException.class,()->RpaResourceService.referenced("{\"nodes\":[{\"id\":\"rpa::one\",\"data\":{\"nodeParam\":\"invalid\"}}]}",42));
    }
    @Test void plainCredentialCannotBeStoredOrUsedAsReference(){
        assertThrows(ServiceException.class,()->RpaResourceService.credential(JSONObject.of("fields",JSONObject.of("apiKey","raw-secret")),"approved"));
        assertEquals("approved",RpaResourceService.credential(JSONObject.of("fields",JSONObject.of("apiKey","")),"approved"));
        assertEquals("approved",RpaResourceService.credential(JSONObject.of("fields",JSONObject.of("apiKey","","credentialRef","approved"),"replaceFields",true),null));
        assertThrows(ServiceException.class,()->RpaResourceService.credential(JSONObject.of("credentialRef","one","fields",JSONObject.of("credentialRef","two")),null));
        assertThrows(ServiceException.class,()->RpaResourceService.credential(JSONObject.of("replaceFields",true),"approved"));
    }
    @Test void unconfiguredDirectoryAndUnexpectedTargetFailBeforeTransport(){
        assertThrows(ServiceException.class,()->directory().list(new RpaRuntimeProperties.Profile()));
        for(String url:List.of("file:///tmp/data","https://user:pass@example.org","https://example.org?key=x","https://example.org#fragment"))assertThrows(ServiceException.class,()->ManagedRpaDirectory.target(url,1));
    }
    @Test void staleOrMissingRevisionCannotOverwriteReadMetadata(){
        var row=java.util.Map.<String,Object>of("revision",3L);
        assertThrows(ServiceException.class,()->RpaResourceService.revision(new JSONObject(),row));
        assertThrows(ServiceException.class,()->RpaResourceService.revision(JSONObject.of("revision",2),row));
        assertThrows(ServiceException.class,()->RpaResourceService.revision(JSONObject.of("revision",3.1),row));
        assertDoesNotThrow(()->RpaResourceService.revision(JSONObject.of("revision",3),row));
    }
    private static RpaRuntimeProperties.Profile profile(MockWebServer server){
        var p=new RpaRuntimeProperties.Profile();p.setDirectoryAllowed(true);p.setEndpoint(server.url("/").toString());p.setAllowedAddresses(List.of("127.0.0.1","0:0:0:0:0:0:0:1"));p.setSecretAlias("rpa-test");p.setSecretProvider("rpa-provider");return p;
    }
    private static ManagedRpaDirectory directory(){
        var secrets=mock(ManagedSecretService.class);
        var metadata=new ManagedSecretService.Metadata("rpa-test","AI","paiflow","rpa-provider","rpa","bearer","RPA test","ACTIVE",1,1,LocalDateTime.now());
        when(secrets.resolve("AI","rpa-test")).thenReturn(new ManagedSecretService.Resolved(metadata,"migration-test-token"));
        return new ManagedRpaDirectory(new ModelPrivateTransport(),secrets);
    }
}
