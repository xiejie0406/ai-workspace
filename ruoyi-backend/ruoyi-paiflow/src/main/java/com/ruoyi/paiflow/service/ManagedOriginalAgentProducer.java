package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.system.secret.ManagedSecretService;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import okhttp3.OkHttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 原Agent compute-only HTTP/SSE出口；固定用途与全部依赖，断流不冒充完成。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ManagedOriginalAgentProducer implements AgentExecutionProvider {
    private static final int FRAME_BYTES=262144,REQUEST_BYTES=2*1024*1024,TOTAL_BYTES=8*1024*1024;
    private final ModelPrivateTransport transport;private final ManagedSecretService secrets;
    private final ScheduledExecutorService monitor=Executors.newScheduledThreadPool(1,r->{var thread=new Thread(r,"paiflow-agent-permit-monitor");thread.setDaemon(true);return thread;});
    private final Set<OkHttpClient> clients=ConcurrentHashMap.newKeySet();
    public ManagedOriginalAgentProducer(ModelPrivateTransport transport,ManagedSecretService secrets){this.transport=transport;this.secrets=secrets;}
    @jakarta.annotation.PreDestroy public void close(){monitor.shutdownNow();for(var client:clients)ModelPrivateTransport.close(client);}
    private record Material(String key,ManagedSecretService.Metadata metadata){@Override public String toString(){return "AgentMaterial[redacted]";}}
    private static final class InvalidProtocol extends RuntimeException {}
    private static final class Budget {long bytes;int frames;boolean failed,ended;}

    @Override public void execute(Request request,Sink sink) {
        boolean attempted=false;OkHttpClient client=null;ScheduledFuture<?> watch=null;var reason=new AtomicReference<String>();var finished=new AtomicBoolean();
        try {
            validate(request);if(!sink.active())throw new IllegalStateException();var material=material(request.profile());
            URI endpoint=endpoint(request.profile().getEndpoint());long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(request.timeoutSeconds());
            String body=request.payload().toJSONString(JSONWriter.Feature.WriteMapNullValue);if(body.getBytes(StandardCharsets.UTF_8).length>REQUEST_BYTES || contains(request.payload(),material.key()))throw new InvalidProtocol();
            client=transport.client(endpoint,Math.min(1800,request.timeoutSeconds()),request.profile().getAllowedAddresses()).newBuilder().callTimeout(java.time.Duration.ofSeconds(request.timeoutSeconds())).readTimeout(java.time.Duration.ofSeconds(request.timeoutSeconds())).build();clients.add(client);final OkHttpClient activeClient=client;
            watch=monitor.scheduleWithFixedDelay(()->{if(finished.get())return;String failure=null;
                if(System.nanoTime()>=deadline)failure="timeout";else try{if(!sink.active())failure="cancelled";else if(!current(request.profile(),material))failure="authorization";}catch(RuntimeException denied){failure="authorization";}
                if(failure!=null && reason.compareAndSet(null,failure))activeClient.dispatcher().cancelAll();
            },0,200,TimeUnit.MILLISECONDS);
            if(System.nanoTime()>=deadline || !sink.active() || !current(request.profile(),material) || reason.get()!=null)throw new IllegalStateException();
            attempted=true;
            var outbound=new okhttp3.Request.Builder().url(endpoint.toString()).header("Accept","text/event-stream").header("Authorization","Bearer "+material.key()).header("X-Consumer-Username",request.profile().getConsumerAppId()).post(okhttp3.RequestBody.create(body,okhttp3.MediaType.get("application/json; charset=utf-8"))).build();
            try(var response=client.newCall(outbound).execute()) {
                if(response.code()!=200 || response.body()==null){sink.uncertain("provider",true);return;}
                String contentType=response.header("Content-Type","");if(!contentType.toLowerCase(Locale.ROOT).startsWith("text/event-stream"))throw new InvalidProtocol();
                try(var input=new BufferedInputStream(response.body().byteStream())) {
                    var budget=new Budget();String event="data";var data=new StringBuilder();boolean hasData=false,first=true;
                    while(true) {
                        if(reason.get()!=null)throw new IOException();String line=line(input,budget);if(line==null){sink.uncertain("protocol",true);return;}
                        if(first){first=false;if(line.startsWith("\ufeff"))line=line.substring(1);}
                        if(line.isEmpty()) {
                            if(hasData || "finish".equals(event)) {
                                if(!sink.active() || !current(request.profile(),material))throw new IllegalStateException();
                                if(dispatch(event,data.toString(),budget,request,material,sink)){finished.set(true);sink.terminal(budget.failed);return;}
                            }
                            event="data";data.setLength(0);hasData=false;continue;
                        }
                        if(line.startsWith(":"))continue;int split=line.indexOf(':');String name=split<0?line:line.substring(0,split);String value=split<0?"":line.substring(split+1);if(value.startsWith(" "))value=value.substring(1);
                        if("event".equals(name)){if(value.length()>128)throw new InvalidProtocol();event=value.isEmpty()?"data":value;}
                        else if("data".equals(name)){if(hasData)data.append('\n');data.append(value);hasData=true;if(data.length()>FRAME_BYTES)throw new InvalidProtocol();}
                    }
                }
            }
        } catch(InvalidProtocol invalid){sink.uncertain("protocol",attempted);}
        catch(IOException failure){sink.uncertain(reason.get()==null?"transport":reason.get(),attempted);}
        catch(RuntimeException denied){sink.uncertain(reason.get()==null?"authorization":reason.get(),attempted);}
        finally{finished.set(true);if(watch!=null)watch.cancel(false);if(client!=null){clients.remove(client);ModelPrivateTransport.close(client);}}
    }

    private static boolean dispatch(String event,String raw,Budget budget,Request request,Material material,Sink sink) {
        if(raw.contains(material.key()))throw new InvalidProtocol();if("ping".equals(event))return false;
        if("[DONE]".equals(raw.strip())){if(budget.frames<1||!budget.failed&&!budget.ended)throw new InvalidProtocol();return true;}
        if("finish".equals(event)){if(!raw.isBlank()){Object decoded;try{decoded=JSON.parse(raw);}catch(RuntimeException control){decoded=null;}if(decoded!=null){if(!(decoded instanceof JSONObject)||contains(decoded,material.key()))throw new InvalidProtocol();frame(parse(raw),budget,request,sink);}}if(budget.frames<1||!budget.failed&&!budget.ended)throw new InvalidProtocol();return true;}
        var parsed=parse(raw);if(contains(parsed,material.key()))throw new InvalidProtocol();frame(parsed,budget,request,sink);return budget.ended;
    }
    private static void frame(JSONObject frame,Budget budget,Request request,Sink sink) {
        try{AgentFramePolicy.validate(frame);}catch(RuntimeException invalid){throw new InvalidProtocol();}if(++budget.frames>10000)throw new InvalidProtocol();if(AgentFramePolicy.failed(frame))budget.failed=true;budget.ended=AgentFramePolicy.terminal(frame);sink.frame(frame);
    }
    private static JSONObject parse(String raw) {
        if(raw.isBlank() || raw.getBytes(StandardCharsets.UTF_8).length>FRAME_BYTES)throw new InvalidProtocol();
        try {var factory=com.fasterxml.jackson.core.JsonFactory.builder().enable(com.fasterxml.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION).streamReadConstraints(com.fasterxml.jackson.core.StreamReadConstraints.builder().maxNestingDepth(64).maxStringLength(FRAME_BYTES).build()).build();try(var parser=factory.createParser(raw)){var mapper=new com.fasterxml.jackson.databind.ObjectMapper(factory);var value=mapper.readTree(parser);if(value==null || !value.isObject() || parser.nextToken()!=null)throw new InvalidProtocol();}return JSON.parseObject(raw);}
        catch(IOException|RuntimeException invalid){throw new InvalidProtocol();}
    }
    private static String line(InputStream input,Budget budget)throws IOException {
        var buffer=new ByteArrayOutputStream();while(true){int value=input.read();if(value<0)return buffer.size()==0?null:decode(buffer.toByteArray());if(++budget.bytes>TOTAL_BYTES)throw new InvalidProtocol();if(value=='\r'){input.mark(1);int next=input.read();if(next=='\n'){if(++budget.bytes>TOTAL_BYTES)throw new InvalidProtocol();}else if(next>=0)input.reset();return decode(buffer.toByteArray());}if(value=='\n')return decode(buffer.toByteArray());if(buffer.size()>=FRAME_BYTES)throw new InvalidProtocol();buffer.write(value);}
    }
    private static String decode(byte[] value)throws IOException {try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(value)).toString();}catch(java.nio.charset.CharacterCodingException invalid){throw new IOException();}}

    /** 显式配置的受控停止契约：code=0、同sid、data.stopped=true且proofId非空。 */
    @Override public StopResult stop(Request request) {
        OkHttpClient client=null;
        try {validate(request);if(request.profile().getStopEndpoint()==null || request.profile().getStopEndpoint().isBlank())return new StopResult(false,null);var material=material(request.profile());URI endpoint=endpoint(request.profile().getStopEndpoint());client=transport.client(endpoint,Math.min(30,request.timeoutSeconds()),request.profile().getAllowedAddresses());clients.add(client);
            if(!current(request.profile(),material))return new StopResult(false,null);
            var payload=JSONObject.of("sid",request.operationId());try(var response=transport.request(client,endpoint,"POST",material.key(),payload.toJSONString())) {
                if(response.code()!=200 || response.body()==null)return new StopResult(false,null);byte[] bytes;try(var input=response.body().byteStream()){bytes=input.readNBytes(64*1024+1);}if(bytes.length>64*1024)return new StopResult(false,null);String raw=decode(bytes);if(raw.contains(material.key()))return new StopResult(false,null);var packet=parse(raw);if(contains(packet,material.key()) || !current(request.profile(),material))return new StopResult(false,null);
                var data=packet.getJSONObject("data");Object code=packet.get("code");if(code==null || !"0".equals(code.toString()) || !request.operationId().equals(packet.get("sid")) || data==null || !Boolean.TRUE.equals(data.get("stopped")) || !(data.get("proofId") instanceof String proof) || proof.isBlank() || proof.length()>512 || proof.chars().anyMatch(Character::isISOControl))return new StopResult(false,null);
                return new StopResult(true,proof);
            }
        } catch(IOException|RuntimeException failed){return new StopResult(false,null);}
        finally{if(client!=null){clients.remove(client);ModelPrivateTransport.close(client);}}
    }
    private static URI endpoint(String raw){try{URI target=URI.create(raw);if(!Set.of("http","https").contains(target.getScheme()) || target.getHost()==null || target.getUserInfo()!=null || target.getRawQuery()!=null || target.getFragment()!=null || target.getRawPath()==null || target.getRawPath().isBlank())throw new IllegalArgumentException();return target;}catch(RuntimeException invalid){throw new IllegalArgumentException("Agent endpoint unavailable");}}
    private static void validate(Request request){var p=request.profile();var payload=request.payload();if(p==null||!p.isEnabled()||!p.isExecutionAllowed()||!p.getAllowedUserIds().contains(request.ownerUserId())||!p.getAllowedSpaceIds().contains(request.spaceId())||request.operationId()==null||!request.operationId().matches("agent-op:[0-9a-f-]{36}")||request.timeoutSeconds()<1||request.timeoutSeconds()>p.getTimeoutSeconds()||p.getTimeoutSeconds()>1800||p.getConsumerAppId()==null||!p.getConsumerAppId().matches("[A-Za-z0-9:_-]{1,128}")||payload==null||payload.getJSONObject("meta_data")==null||!request.operationId().equals(payload.getJSONObject("meta_data").get("caller_sid"))||!Boolean.TRUE.equals(payload.get("stream"))||payload.getIntValue("max_loop_count")<1||payload.getIntValue("max_loop_count")>p.getMaxLoopCount()||!Set.of("model_config","instruction","plugin","messages","meta_data","stream","max_loop_count").equals(payload.keySet()))throw new IllegalArgumentException("Agent fixed compute unavailable");}
    private Material material(AgentRuntimeProperties.Profile p){var resolved=secrets.resolve("AI",p.getSecretAlias());var m=resolved.metadata();if(!"ACTIVE".equals(m.status()) || !"paiflow".equals(m.projectCode()) || !Objects.equals(p.getSecretProvider(),m.providerCode()) || !"agent".equals(m.capabilityCode()) || !"bearer".equals(m.authMode()) || resolved.value()==null || resolved.value().isBlank() || resolved.value().length()>16384 || resolved.value().chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Agent managed purpose unavailable");return new Material(resolved.value(),m);}
    private boolean current(AgentRuntimeProperties.Profile profile,Material expected){var now=material(profile);return now.metadata().rowVersion()==expected.metadata().rowVersion() && Objects.equals(now.metadata().activeVersion(),expected.metadata().activeVersion()) && MessageDigest.isEqual(now.key().getBytes(StandardCharsets.UTF_8),expected.key().getBytes(StandardCharsets.UTF_8));}
    private static boolean contains(Object raw,String key){var pending=new ArrayDeque<Object>();if(raw!=null)pending.add(raw);int count=0;while(!pending.isEmpty()){if(++count>100000)return true;Object value=pending.removeLast();if(value instanceof Map<?,?> map){for(var entry:map.entrySet()){if(String.valueOf(entry.getKey()).contains(key))return true;if(entry.getValue()!=null)pending.add(entry.getValue());}}else if(value instanceof Collection<?> list){for(Object item:list)if(item!=null)pending.add(item);}else if(value.toString().contains(key))return true;}return false;}
}
