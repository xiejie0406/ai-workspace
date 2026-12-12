package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OriginalTtsTransportTest {
 @Test void qwenUsesOriginalSdkWireAndPrivateDownloadWithoutForwardingCredentials()throws Exception{
  var privateTransport=mock(ModelPrivateTransport.class);var client=mock(OkHttpClient.class,RETURNS_DEEP_STUBS);when(privateTransport.client(any(),anyInt(),anyList())).thenReturn(client);var requests=new java.util.concurrent.CopyOnWriteArrayList<Request>();byte[] wav=OriginalTtsMigrationTest.wav(16000,4);
  when(client.newCall(any())).thenAnswer(i->{Request request=i.getArgument(0);requests.add(request);var call=mock(Call.class);String url=request.url().toString();ResponseBody body=url.startsWith(OriginalTtsTransport.QWEN.toString())?ResponseBody.create("{\"output\":{\"audio\":{\"url\":\"https://audio.example.com/private.wav?sig=provider-only\"}}}",MediaType.get("application/json")):ResponseBody.create(wav,MediaType.get("audio/wav"));when(call.execute()).thenReturn(new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(body).build());return call;});
  var g=new OriginalTtsAuthority.Grant("qwen",null,"qwen-tts","key",null,8000,1024,5,List.of("Cherry"),List.of("audio.example.com"),"hash");var service=new OriginalTtsTransport(privateTransport);try{var audio=service.synthesize(g,new OriginalTtsAuthority.Material("unit-private-key",null,"v1",null),"hello","Cherry",50,()->true,Instant.now().plusSeconds(5));assertArrayEquals(wav,audio.bytes());assertEquals(2,requests.size());assertEquals("Bearer unit-private-key",requests.get(0).header("Authorization"));assertNull(requests.get(1).header("Authorization"));var buffer=new okio.Buffer();requests.getFirst().body().writeTo(buffer);var wire=JSONObject.parseObject(buffer.readUtf8());assertEquals("qwen-tts",wire.get("model"));assertEquals("Cherry",wire.getJSONObject("input").get("voice"));assertEquals("hello",wire.getJSONObject("input").get("text"));}finally{service.close();}
 }
 @Test void smartWsUsesOriginalRequestAndOnlyRealStatusTwoCompletes(){var f=new Fixture();var sent=new AtomicReference<String>();when(f.socket.send(anyString())).thenAnswer(i->{sent.set(i.getArgument(0));return true;});f.frames(List.of(frame(1,new byte[]{(byte)255,(byte)251}),frame(2,new byte[]{1,2})),false);var result=f.call();assertArrayEquals(new byte[]{(byte)255,(byte)251,1,2},result.bytes());assertEquals("audio/mpeg",result.contentType());var request=JSONObject.parseObject(sent.get());assertEquals("xiaoyan",request.getJSONObject("parameter").getJSONObject("tts").get("vcn"));verify(f.socket).close(1000,"Completed");}
 @Test void cleanCloseBeforeProviderFinishIsUnknownNotSyntheticSuccess(){var f=new Fixture();f.frames(List.of(frame(1,new byte[]{(byte)255,(byte)251,1,2})),true);var failure=assertThrows(OriginalTtsTransport.Failure.class,f::call);assertTrue(failure.sent);assertFalse(failure.providerConfirmed);}
 @Test void explicitProviderErrorIsDistinctFromUnconfirmedTransportFailure(){var f=new Fixture();f.frames(List.of("{\"header\":{\"code\":1001}}"),false);var failure=assertThrows(OriginalTtsTransport.Failure.class,f::call);assertTrue(failure.providerConfirmed);assertTrue(failure.sent);}
 @Test void invalidBase64OrExcessAudioCannotCreatePrivateResult(){var f=new Fixture();f.frames(List.of("{\"header\":{\"code\":0},\"payload\":{\"audio\":{\"status\":2,\"audio\":\"!invalid\"}}}"),false);assertThrows(OriginalTtsTransport.Failure.class,f::call);var other=new Fixture();other.frames(List.of(frame(2,new byte[2048])),false);assertThrows(OriginalTtsTransport.Failure.class,other::call);}
 @Test void preDispatchCancelDoesNotEvenCreateAWebSocket(){var f=new Fixture();assertFalse(assertThrows(OriginalTtsTransport.Failure.class,()->f.transport.synthesize(f.grant,f.material,"text","xiaoyan",50,()->false,Instant.now().plusSeconds(5))).sent);verifyNoInteractions(f.privateTransport);f.transport.close();}
 private static String frame(int state,byte[] bytes){return JSONObject.of("header",JSONObject.of("code",0),"payload",JSONObject.of("audio",JSONObject.of("status",state,"audio",Base64.getEncoder().encodeToString(bytes)))).toJSONString();}
 static class Fixture {
  final ModelPrivateTransport privateTransport=mock(ModelPrivateTransport.class);final OkHttpClient client=mock(OkHttpClient.class,RETURNS_DEEP_STUBS);final WebSocket socket=mock(WebSocket.class);final OriginalTtsTransport transport=new OriginalTtsTransport(privateTransport);
  final OriginalTtsAuthority.Grant grant=new OriginalTtsAuthority.Grant("spark","app",null,"key","secret",8000,1024,5,List.of("xiaoyan"),List.of(),"hash");final OriginalTtsAuthority.Material material=new OriginalTtsAuthority.Material("private-key","private-secret","v1","v2");
  Fixture(){when(privateTransport.client(any(),anyInt(),anyList())).thenReturn(client);when(socket.send(anyString())).thenReturn(true);}
  void frames(List<String> frames,boolean close){when(client.newWebSocket(any(),any())).thenAnswer(i->{WebSocketListener listener=i.getArgument(1);listener.onOpen(socket,null);for(String frame:frames)listener.onMessage(socket,frame);if(close)listener.onClosed(socket,1000,"EOF");return socket;});}
  OriginalTtsTransport.Audio call(){try{return transport.synthesize(grant,material,"text","xiaoyan",50,()->true,Instant.now().plusSeconds(5));}finally{transport.close();}}
 }
}
