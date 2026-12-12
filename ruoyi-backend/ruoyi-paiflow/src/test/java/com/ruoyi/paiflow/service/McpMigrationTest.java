package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.McpMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class McpMigrationTest {
    @Test void originalCatalogProjectsOriginalPageFieldsAndSchema(){
        var p=profile();var view=McpResourceService.view(p);
        assertEquals("server-one",view.get("id"));assertEquals("工具目录",view.get("name"));
        assertEquals("https://mcp.example.org/sse",view.get("server_url"));
        assertEquals("query",view.getJSONArray("tools").getJSONObject(0).get("name"));
        assertFalse(view.containsKey("gatewayUrl"));assertFalse(view.containsKey("secretAlias"));
    }
    @Test void mismatchedIdAndExternalSchemaReferenceAreRejected(){
        var mismatch=profile();mismatch.setServerId("other");assertThrows(ServiceException.class,()->McpResourceService.catalog(mismatch));
        var invalid=profile();invalid.setCatalogJson(invalid.getCatalogJson().replace("\"type\":\"object\"","\"$ref\":\"https://example.org/schema\""));
        assertThrows(ServiceException.class,()->McpResourceService.catalog(invalid));
    }
    @Test void gatewayPreservesExactOriginalLinkBodyAndDoesNotFollowRedirects() throws Exception {
        try(var server=new MockWebServer()){
            server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":{\"content\":[{\"type\":\"text\",\"text\":\"answer\"}]}}"));
            var p=profile();p.setGatewayUrl(server.url("/gateway/").toString());p.setAllowedAddresses(List.of("127.0.0.1","0:0:0:0:0:0:0:1"));
            var payload=JSONObject.of("mcp_server_id","server-one","mcp_server_url",p.getServerUrl(),"tool_name","query","tool_args",JSONObject.of("question","hello"));
            var outcome=client().invoke(p,payload);assertEquals("COMPLETED",outcome.state());assertEquals("answer",outcome.result().getJSONArray("content").getJSONObject(0).get("text"));
            var request=server.takeRequest();assertEquals("/gateway/api/v1/mcp/call_tool",request.getPath());assertEquals(payload,JSON.parseObject(request.getBody().readUtf8()));
            server.enqueue(new MockResponse().setResponseCode(302).setHeader("Location","https://example.invalid"));
            assertEquals("FAILED",client().invoke(p,payload).state());assertEquals(2,server.getRequestCount());
        }
    }
    @Test void missingCodeOrContentDoesNotReportEmptySuccess() throws Exception {
        try(var server=new MockWebServer()){
            var p=profile();p.setGatewayUrl(server.url("/").toString());p.setAllowedAddresses(List.of("127.0.0.1","0:0:0:0:0:0:0:1"));
            for(String body:List.of("{\"data\":{\"content\":[]}}","{\"code\":null,\"data\":{\"content\":[]}}","{\"code\":0.1,\"data\":{\"content\":[]}}","{\"code\":0,\"data\":{}}","{\"code\":0,\"data\":{\"isError\":true,\"content\":[]}}")){
                server.enqueue(new MockResponse().setBody(body));assertEquals("FAILED",client().invoke(p,new JSONObject()).state());
            }
        }
    }
    @Test void unsafeTargetsAndDisabledInvocationFailBeforeTransport(){
        for(String value:List.of("file:///tmp/x","https://user:pass@example.org","https://example.org?q=x","https://example.org#x"))assertThrows(ServiceException.class,()->ManagedMcpClient.target(value));
        var p=profile();p.setInvocationAllowed(false);assertThrows(ServiceException.class,()->client().invoke(p,new JSONObject()));
    }
    @Test void idempotentReplayReturnsSavedResultWithoutDispatchingAgain(){
        var calls=mock(ManagedMcpClient.class);when(calls.invoke(any(),any())).thenReturn(new ManagedMcpClient.Outcome(JSONObject.of("content",JSONArray.of(JSONObject.of("type","text","text","answer"))),"COMPLETED"));
        var mapper=mock(McpMapper.class);var saved=new AtomicReference<Map<String,Object>>();
        when(mapper.find(eq(42L),eq(7L),eq("request-one"))).thenAnswer(i->saved.get());
        when(mapper.insert(any())).thenAnswer(i->{Map<String,Object> supplied=i.getArgument(0);saved.set(new LinkedHashMap<>(supplied));return 1;});
        when(mapper.finish(any())).thenAnswer(i->{Map<String,Object> supplied=i.getArgument(0);saved.set(new LinkedHashMap<>(supplied));return 1;});
        var service=service(calls,mapper);var body=body();
        assertEquals("answer",service.debug("42","request-one",body).getJSONArray("content").getJSONObject(0).get("text"));
        assertEquals("answer",service.debug("42","request-one",body).getJSONArray("content").getJSONObject(0).get("text"));
        verify(calls,times(1)).invoke(any(),any());
        var conflict=body();conflict.getJSONObject("toolArgs").put("question","different");assertThrows(ServiceException.class,()->service.debug("42","request-one",conflict));
        verify(calls,times(1)).invoke(any(),any());
    }
    @Test void arbitraryServerUrlAndSchemaMismatchCannotReachGateway(){
        var calls=mock(ManagedMcpClient.class);var service=service(calls,mock(McpMapper.class));
        var changedTarget=body();changedTarget.put("mcpServerUrl","http://127.0.0.1/private");assertThrows(ServiceException.class,()->service.debug("42","request-one",changedTarget));
        var invalid=body();invalid.getJSONObject("toolArgs").put("question",42);assertThrows(ServiceException.class,()->service.debug("42","request-one",invalid));
        verifyNoInteractions(calls);
    }
    private static JSONObject body(){return JSONObject.of("mcpServerId","server-one","mcpServerUrl","https://mcp.example.org/sse","toolId","server-one","toolName","query","toolArgs",JSONObject.of("question","hello"));}
    private static McpRuntimeProperties.Profile profile(){
        var p=new McpRuntimeProperties.Profile();p.setServerId("server-one");p.setServerUrl("https://mcp.example.org/sse");p.setGatewayUrl("https://gateway.example.org");
        p.setEnabled(true);p.setInvocationAllowed(true);p.setReadOnlyTools(List.of("query"));p.setAllowedUserIds(List.of(7L));p.setAllowedSpaceIds(List.of(42L));
        p.setCatalogJson("{\"id\":\"server-one\",\"mcp\":{\"name\":\"工具目录\",\"tools\":[{\"name\":\"query\",\"inputSchema\":{\"type\":\"object\",\"required\":[\"question\"],\"properties\":{\"question\":{\"type\":\"string\"}}}}]}}");return p;
    }
    private static ManagedMcpClient client(){return new ManagedMcpClient(new ModelPrivateTransport(),mock(ManagedSecretService.class));}
    private static McpResourceService service(ManagedMcpClient client,McpMapper mapper){
        var props=new McpRuntimeProperties();props.setProfiles(List.of(profile()));var access=mock(ResourceAccessService.class);var defaults=mock(DefaultPersonalSpaceService.class);
        when(defaults.select(eq("42"),isNull(),anyString())).thenReturn(new DefaultPersonalSpaceService.Selection(7L,42L,false));when(defaults.existing(any(),anyString())).thenReturn(42L);
        var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        return new McpResourceService(props,defaults,access,client,mapper,tx);
    }
}
