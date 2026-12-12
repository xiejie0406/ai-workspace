package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.KnowledgeRecord;
import java.util.*;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class KnowledgeOriginalIndexPortTest {
 MockWebServer server;KnowledgeOriginalIndexPort port;KnowledgeRecord repo,file,chunk;
 @BeforeEach void init() throws Exception{server=new MockWebServer();server.start();port=new KnowledgeOriginalIndexPort(new ModelPrivateTransport(),server.url("/").toString(),"","127.0.0.1");repo=new KnowledgeRecord();repo.setId(1L);repo.setSpaceId(10L);repo.setOwnerUserId(7L);repo.setTag("AIUI-RAG2");file=new KnowledgeRecord();file.setId(2L);file.setName("sample.txt");file.setContent("original text");file.setType("txt");file.setIndexDocumentId("fixed-doc");chunk=new KnowledgeRecord();chunk.setId(3L);chunk.setEnabled(1);chunk.setContent("original text");}
 @AfterEach void close()throws Exception{server.shutdown();}
 @Test void savesOriginalChunkIdProtocol()throws Exception{server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":{}}"));port.save(repo,file,"fixed-doc",List.of(chunk));var request=server.takeRequest(2,TimeUnit.SECONDS);assertEquals("/v1/chunks/save",request.getPath());var body=JSON.parseObject(request.getBody().readUtf8());assertEquals("fixed-doc",body.getString("docId"));assertEquals("3",body.getJSONArray("chunks").getJSONObject(0).getString("chunkId"));}
 @Test void partialFailureCannotActivateIndex(){server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":{\"failedChunk\":{\"chunkId\":\"3\"}}}"));assertThrows(ServiceException.class,()->port.save(repo,file,"fixed-doc",List.of(chunk)));}
 @Test void retrievalNeverLeaksOtherDocument(){server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":[{\"docId\":\"foreign\",\"content\":\"secret\"}]}"));assertThrows(ServiceException.class,()->port.search(repo,"q",5,List.of(file)));}
 @Test void retrievalUsesFixedCurrentDocumentList()throws Exception{server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":[{\"docId\":\"fixed-doc\",\"content\":\"original text\"}]}"));var result=port.search(repo,"q",5,List.of(file));assertEquals(2L,result.get(0).getLong("fileId"));var request=server.takeRequest(2,TimeUnit.SECONDS);assertEquals(List.of("fixed-doc"),JSON.parseObject(request.getBody().readUtf8()).getJSONObject("match").getJSONArray("docIds"));}
 @Test void splitPreservesOriginalMultipartFields()throws Exception{server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":[{\"content\":\"original text\",\"references\":{}}]}"));port.split(repo,file,JSONObject.of("sliceConfig",JSONObject.of("type",0,"lengthRange",JSONArray.of(16,256),"seperator",JSONArray.of("."))));var request=server.takeRequest(2,TimeUnit.SECONDS);assertEquals("/v1/document/upload",request.getPath());String body=request.getBody().readUtf8();assertTrue(body.contains("name=\"lengthRange\""));assertTrue(body.contains("[16,256]"));assertTrue(body.contains("original text"));}
 @Test void encodedPrivateEchoIsRejectedWithoutLeakingKey(){port=new KnowledgeOriginalIndexPort(new ModelPrivateTransport(),server.url("/").toString(),"private-key","127.0.0.1");server.enqueue(new MockResponse().setBody("{\"code\":0,\"data\":{\"echo\":\"\\u0070rivate-key\"}}"));var error=assertThrows(ServiceException.class,()->port.save(repo,file,"fixed-doc",List.of(chunk)));assertFalse(error.getMessage().contains("private-key"));}
 @Test void invalidJsonErrorDoesNotEchoRemoteBody(){server.enqueue(new MockResponse().setBody("private-remote-body-not-json"));var error=assertThrows(ServiceException.class,()->port.save(repo,file,"fixed-doc",List.of(chunk)));assertFalse(error.getMessage().contains("private-remote-body"));}
 @Test void missingNullBooleanFractionalCodeCannotBecomeZeroSuccess(){for(String value:List.of("null","false","0.1")){server.enqueue(new MockResponse().setBody("{\"code\":"+value+",\"data\":{}}"));assertThrows(ServiceException.class,()->port.save(repo,file,"fixed-doc",List.of(chunk)));}}
}
