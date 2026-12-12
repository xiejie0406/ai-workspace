package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.alibaba.dashscope.aigc.multimodalconversation.*;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.io.*;
import okhttp3.*;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 原Smart WS/Qwen SDK请求语义的正式私有出口；SDK只编码，不持有网络客户端。 */
@Component @ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
class OriginalTtsTransport {
 static final URI QWEN=URI.create("https://dashscope.aliyuncs.com/api/v1/services/aigc/multimodal-generation/generation");
 static class Failure extends RuntimeException {final boolean sent,providerConfirmed;Failure(boolean sent,boolean providerConfirmed){super("语音合成未获得可交付的真实完成证据");this.sent=sent;this.providerConfirmed=providerConfirmed;}}
 record Audio(byte[] bytes,String contentType,String filename){}
 private final ModelPrivateTransport transport;
 private final ExecutorService io=new ThreadPoolExecutor(2,2,0L,TimeUnit.MILLISECONDS,new SynchronousQueue<>(),r->{var t=new Thread(r,"paiflow-private-tts");t.setDaemon(true);return t;});
 OriginalTtsTransport(ModelPrivateTransport transport){this.transport=transport;}
 @jakarta.annotation.PreDestroy public void close(){io.shutdownNow();}
 Audio synthesize(OriginalTtsAuthority.Grant grant,OriginalTtsAuthority.Material material,String text,String voice,int speed,BooleanSupplier active,Instant end){
  var sent=new AtomicBoolean();try{if(!active.getAsBoolean())throw new Failure(false,false);return "spark".equals(grant.source())?smart(grant,material,text,voice,speed,active,end,sent):qwen(grant,material,text,voice,active,end,sent);}catch(Failure failure){throw failure;}catch(RuntimeException failure){throw new Failure(sent.get(),false);}
 }
 private Audio smart(OriginalTtsAuthority.Grant g,OriginalTtsAuthority.Material m,String text,String voice,int speed,BooleanSupplier active,Instant end,AtomicBoolean sent){
  int seconds=seconds(g,end);var client=transport.client(URI.create(TtsSigningService.ENDPOINT),seconds,List.of());var result=new CompletableFuture<byte[]>();var bytes=new ByteArrayOutputStream();
  WebSocket socket=null;
  try{String signed=TtsSigningService.signedUrl(Instant.now().getEpochSecond(),m.key(),m.secret());socket=client.newWebSocket(new Request.Builder().url(signed).build(),new WebSocketListener(){
   @Override public void onOpen(WebSocket ws,Response response){if(!active.getAsBoolean()){result.completeExceptionally(new Failure(false,false));ws.cancel();return;}sent.set(true);if(!ws.send(OriginalTtsAudio.smartRequest(g.appId(),text,voice,speed).toJSONString()))result.completeExceptionally(new Failure(true,false));}
   @Override public void onMessage(WebSocket ws,String frame){try{if(frame.length()>Math.min(2*g.maximumAudioBytes(),4*1024*1024)||!active.getAsBoolean())throw new Failure(sent.get(),false);var response=JSON.parseObject(frame);var header=response.getJSONObject("header");if(header==null||!header.containsKey("code"))throw new Failure(sent.get(),false);if(header.getIntValue("code")!=0)throw new Failure(sent.get(),true);var payload=response.getJSONObject("payload");var audio=payload==null?null:payload.getJSONObject("audio");if(audio==null||!(audio.get("audio") instanceof String encoded)||!audio.containsKey("status"))throw new Failure(sent.get(),false);byte[] part=Base64.getDecoder().decode(encoded);if(part.length>g.maximumAudioBytes()-bytes.size())throw new Failure(sent.get(),false);bytes.writeBytes(part);int status=audio.getIntValue("status");if(status<0||status>2)throw new Failure(sent.get(),false);if(status==2){byte[] output=bytes.toByteArray();OriginalTtsAudio.mp3(output,g.maximumAudioBytes());result.complete(output);ws.close(1000,"Completed");}}catch(RuntimeException invalid){result.completeExceptionally(invalid instanceof Failure?invalid:new Failure(sent.get(),false));ws.cancel();}}
   @Override public void onFailure(WebSocket ws,Throwable failure,Response response){result.completeExceptionally(new Failure(sent.get(),false));}
   @Override public void onClosed(WebSocket ws,int code,String reason){if(!result.isDone())result.completeExceptionally(new Failure(sent.get(),false));}
  });byte[] output=await(result,active,end,sent);return new Audio(output,"audio/mpeg","speech.mp3");}finally{if(socket!=null)socket.cancel();ModelPrivateTransport.close(client);}
 }
 private Audio qwen(OriginalTtsAuthority.Grant g,OriginalTtsAuthority.Material m,String text,String voice,BooleanSupplier active,Instant end,AtomicBoolean sent){
  var pieces=OriginalTtsAudio.chunks(text,500);var bytes=new ArrayList<byte[]>();long total=0;for(int index=0;index<pieces.size();index++){
   if(index>0){long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(1);while(System.nanoTime()<until){check(active,end,sent);try{Thread.sleep(50);}catch(InterruptedException stop){Thread.currentThread().interrupt();throw new Failure(sent.get(),false);}}}
   AudioParameters.Voice selected=AudioParameters.Voice.CHERRY;for(var v:AudioParameters.Voice.values())if(v.name().equalsIgnoreCase(voice)||v.getValue().equalsIgnoreCase(voice)){selected=v;break;}
   // 原SDK默认声线回退Cherry保持；该实际声线也必须在本次运维批准清单内。
   if(!g.voices().stream().anyMatch(v->v.equalsIgnoreCase(voice))||!g.voices().stream().anyMatch(v->v.equalsIgnoreCase(selectedVoice(voice))))throw new Failure(sent.get(),false);
   var param=MultiModalConversationParam.builder().apiKey(m.key()).model(g.model()).text(pieces.get(index)).voice(selected).build();
   String response=request(QWEN,"POST",m.key(),param.getHttpBody().toString(),64*1024,g,active,end,sent);
   JSONObject data;try{data=JSON.parseObject(response);}catch(RuntimeException invalid){throw new Failure(true,false);}var output=data.getJSONObject("output");var audio=output==null?null:output.getJSONObject("audio");if(audio==null||audio.getString("url")==null)throw new Failure(true,data.containsKey("code"));URI target=audioTarget(audio.getString("url"),g.audioHosts());byte[] part=download(target,g,active,end,sent);OriginalTtsAudio.wav(part,g.maximumAudioBytes());total+=part.length;if(total>g.maximumAudioBytes())throw new Failure(true,false);bytes.add(part);
  }return new Audio(OriginalTtsAudio.mergeWav(bytes,g.maximumAudioBytes()),"audio/wav","speech.wav");
 }
 static String selectedVoice(String input){for(var v:AudioParameters.Voice.values())if(v.name().equalsIgnoreCase(input)||v.getValue().equalsIgnoreCase(input))return v.getValue();return AudioParameters.Voice.CHERRY.getValue();}
 static URI audioTarget(String value,List<String> hosts){try{URI u=URI.create(value);if(!"https".equals(u.getScheme())||u.getHost()==null||!hosts.contains(u.getHost().toLowerCase(Locale.ROOT))||u.getUserInfo()!=null||u.getFragment()!=null||u.getPort()!=-1&&u.getPort()!=443||u.getRawPath()==null||u.getRawPath().isBlank()||value.length()>8192)throw new IllegalArgumentException();return u;}catch(RuntimeException failure){throw new Failure(true,false);}}
 private String request(URI target,String method,String key,String body,int max,OriginalTtsAuthority.Grant g,BooleanSupplier active,Instant end,AtomicBoolean sent){byte[] bytes=http(target,method,key,body,max,g,active,end,sent);return new String(bytes,java.nio.charset.StandardCharsets.UTF_8);}
 private byte[] download(URI target,OriginalTtsAuthority.Grant g,BooleanSupplier active,Instant end,AtomicBoolean sent){return http(target,"GET",null,null,g.maximumAudioBytes(),g,active,end,sent);}
 private byte[] http(URI target,String method,String key,String body,int max,OriginalTtsAuthority.Grant g,BooleanSupplier active,Instant end,AtomicBoolean sent){
  check(active,end,sent);var client=transport.client(target,seconds(g,end),List.of());var request=new Request.Builder().url(target.toString());if(key!=null)request.header("Authorization","Bearer "+key);request.method(method,"POST".equals(method)?RequestBody.create(body,MediaType.get("application/json; charset=utf-8")):null);var call=client.newCall(request.build());Future<byte[]> future=null;
  try{future=io.submit(()->{check(active,end,sent);sent.set(true);try(var response=call.execute()){if(response.code()!=200)throw new Failure(true,"POST".equals(method));if(response.body()==null)throw new Failure(true,false);byte[] bytes=response.body().byteStream().readNBytes(max+1);if(bytes.length>max)throw new Failure(true,false);return bytes;}});return await(future,active,end,sent);}catch(RejectedExecutionException busy){throw new Failure(sent.get(),false);}finally{call.cancel();if(future!=null)future.cancel(true);ModelPrivateTransport.close(client);}
 }
 private static <T>T await(Future<T> future,BooleanSupplier active,Instant end,AtomicBoolean sent){while(true){check(active,end,sent);try{return future.get(100,TimeUnit.MILLISECONDS);}catch(TimeoutException waiting){/* 同一操作等待，不重发。 */}catch(InterruptedException stop){Thread.currentThread().interrupt();throw new Failure(sent.get(),false);}catch(ExecutionException failed){if(failed.getCause() instanceof Failure known)throw known;throw new Failure(sent.get(),false);}}}
 private static void check(BooleanSupplier active,Instant end,AtomicBoolean sent){if(!active.getAsBoolean()||!Instant.now().isBefore(end))throw new Failure(sent.get(),false);}
 private static int seconds(OriginalTtsAuthority.Grant g,Instant end){long seconds=Duration.between(Instant.now(),end).getSeconds();if(seconds<1)throw new Failure(false,false);return(int)Math.min(g.timeoutSeconds(),seconds);}
}
