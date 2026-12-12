package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.net.URI;
import java.util.*;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class SandboxRunnerPortTest {
 MockWebServer server;SandboxRuntimeCatalog.Profile profile;SandboxRunnerPort port;
 final String id="sandbox-op:12345678-1234-4234-8234-123456789012",digest="d".repeat(64),key="private-sandbox-key-1234567890";
 @BeforeEach void setup()throws Exception{server=new MockWebServer();server.start();profile=new SandboxRuntimeCatalog.Profile(server.url("/").uri(),List.of("127.0.0.1","0:0:0:0:0:0:0:1"),"alias","docker","managed:alias:1:1","fixture.invalid/python@sha256:"+"1".repeat(64),60,262144,128,1,64,32,List.of(42L),List.of(3L),"c".repeat(64),"b".repeat(64));var catalog=mock(SandboxRuntimeCatalog.class);when(catalog.material(profile)).thenReturn(key);port=new SandboxRunnerPort(new ModelPrivateTransport(),catalog);}
 @AfterEach void close()throws Exception{server.shutdown();}
 JSONObject proof(){String text="{\"answer\":\"原输出\"}";return JSONObject.of("schemaVersion",SandboxRunnerPort.SCHEMA,"jobId",id,"requestHash",digest,"configHash",profile.configHash(),"state","completed","stopped",true,"output",text,"outputHash",DataRuntimeCatalog.sha(text),"reasonCode",null);}
 @Test void exactJobProofAndReleaseAreActuallyReadBack()throws Exception{server.enqueue(new MockResponse().setBody(proof().toJSONString(JSONWriter.Feature.WriteMapNullValue)));assertEquals("completed",port.submit(profile,id,"not executed",10,digest).get("state"));var request=server.takeRequest();assertEquals("/v1/jobs",request.getPath());assertEquals("Bearer "+key,request.getHeader("Authorization"));assertEquals(digest,JSON.parseObject(request.getBody().readUtf8()).get("requestHash"));server.enqueue(new MockResponse().setBody(JSONObject.of("released",true,"jobId",id).toJSONString()));port.release(profile,id,digest);}
 @Test void wrongOutputHashAndWrongJobAndFalseStoppedAreRejected(){for(String field:List.of("outputHash","jobId","stopped")){var p=proof();p.put(field,"stopped".equals(field)?false:"wrong");server.enqueue(new MockResponse().setBody(p.toJSONString(JSONWriter.Feature.WriteMapNullValue)));assertEquals(502,assertThrows(ServiceException.class,()->port.status(profile,id,digest)).getCode());}}
 @Test void rawEscapedAndInvalidJsonPrivateEchoCannotEscape(){String escaped=key.chars().mapToObj(c->String.format("\\u%04x",c)).collect(java.util.stream.Collectors.joining());for(String body:List.of("{\"echo\":\""+key+"\"}","{\"echo\":\""+escaped+"\"}","invalid "+key)){server.enqueue(new MockResponse().setBody(body));var error=assertThrows(ServiceException.class,()->port.status(profile,id,digest));assertFalse(error.getMessage().contains(key));assertNull(error.getCause());}}
 @Test void redirectIsNotFollowedAndAmbiguousHttpFailureNeverBecomesStopped(){server.enqueue(new MockResponse().setResponseCode(302).addHeader("Location",server.url("/other")));assertThrows(ServiceException.class,()->port.submit(profile,id,"no execution",10,digest));assertEquals(1,server.getRequestCount());server.enqueue(new MockResponse().setResponseCode(500).setBody("{\"errorCode\":\"UNAUTHORIZED\"}"));assertThrows(ServiceException.class,()->port.submit(profile,id,"no execution",10,digest));}
 @Test void documentedPreDispatchRejectionIsTheOnlySyntheticStoppedProof(){server.enqueue(new MockResponse().setResponseCode(429).setBody("{\"errorCode\":\"RUNNER_CAPACITY\"}"));var result=port.submit(profile,id,"no execution",10,digest);assertEquals("failed",result.get("state"));assertEquals(true,result.get("stopped"));assertEquals(true,result.get("rejectionProof"));server.enqueue(new MockResponse().setResponseCode(429).setBody("{\"errorCode\":\"RUNNER_CAPACITY\",\"extra\":1}"));assertThrows(ServiceException.class,()->port.submit(profile,id,"no execution",10,digest));}
}
