package com.ruoyi.paiflow.adapter.legacy;
import com.ruoyi.paiflow.service.CanvasPresenceService;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.*;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
/** 原flow-canvas-hold人数/心跳协议；HTTP握手必须已经由若依认证，不解析query token或UID。 */
@Configuration @EnableWebSocket @ConditionalOnProperty(prefix="paiflow",name={"enabled","canvas-presence.enabled"},havingValue="true")
public class LegacyCanvasWebSocketConfiguration implements WebSocketConfigurer {
 private final CanvasPresenceService presence;private final ScheduledExecutorService scheduler;private final String[] origins;
 public LegacyCanvasWebSocketConfiguration(CanvasPresenceService presence,@Qualifier("scheduledExecutorService")ScheduledExecutorService scheduler,@Value("${paiflow.canvas-presence.allowed-origins:}")String origins){this.presence=presence;this.scheduler=scheduler;this.origins=Arrays.stream(origins.split(",")).map(String::trim).filter(v->!v.isEmpty()).toArray(String[]::new);for(String origin:this.origins)if(origin.contains("*")||!origin.matches("https?://[^/?#]+"))throw new IllegalArgumentException("画布Origin须为明确HTTP/HTTPS来源");}
 @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){registry.addHandler(new Stream(),"/paiflow/legacy/flow-canvas-hold").addInterceptors(new Handshake()).setAllowedOrigins(origins);}
 final class Handshake implements HandshakeInterceptor {
  @Override public boolean beforeHandshake(ServerHttpRequest request,ServerHttpResponse response,WebSocketHandler handler,Map<String,Object> attributes){try{if(request.getPrincipal()==null)return false;var params=UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();if(!Set.of("flowId","spaceId").containsAll(params.keySet())||params.values().stream().anyMatch(v->v.size()!=1))return false;attributes.put("paiflowCanvasBinding",presence.bind(request.getHeaders().getFirst("space-id"),params.getFirst("spaceId"),params.getFirst("flowId")));return true;}catch(RuntimeException failure){return false;}}
  @Override public void afterHandshake(ServerHttpRequest r,ServerHttpResponse s,WebSocketHandler h,Exception failure){}
 }
 final class Stream extends TextWebSocketHandler {
  record Connection(CanvasPresenceService.Binding binding,String id,ScheduledFuture<?> expiry){}
  final Map<String,Connection> live=new ConcurrentHashMap<>();
  @Override public void afterConnectionEstablished(WebSocketSession session)throws Exception{session.setTextMessageSizeLimit(128);session.setBinaryMessageSizeLimit(1);if(!(session.getAttributes().get("paiflowCanvasBinding") instanceof CanvasPresenceService.Binding binding)){session.close(CloseStatus.POLICY_VIOLATION);return;}String connection=UUID.randomUUID().toString();try{synchronized(live){if(live.size()>=1024)throw new IllegalStateException();long count=presence.enter(binding,connection);var expiry=scheduler.schedule(()->finish(session),10,TimeUnit.MINUTES);live.put(session.getId(),new Connection(binding,connection,expiry));session.sendMessage(new TextMessage(Long.toString(count)));}}catch(Exception failure){try{presence.leave(binding,connection);}catch(RuntimeException retained){}finish(session);}}
  @Override protected void handleTextMessage(WebSocketSession session,TextMessage message)throws Exception{var connection=live.get(session.getId());if(connection==null){finish(session);return;}try{session.sendMessage(new TextMessage(presence.message(connection.binding(),connection.id(),message.getPayload())));}catch(RuntimeException failure){finish(session);}}
  @Override protected void handleBinaryMessage(WebSocketSession session,BinaryMessage message){finish(session);}
  @Override public void handleTransportError(WebSocketSession session,Throwable failure){finish(session);}
  @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status){remove(session);}
  void remove(WebSocketSession session){var connection=live.remove(session.getId());if(connection!=null){connection.expiry().cancel(false);try{presence.leave(connection.binding(),connection.id());}catch(RuntimeException retained){/* 共享Redis TTL自行淘汰，不重试也不清其他连接。 */}}}
  void finish(WebSocketSession session){remove(session);try{if(session.isOpen())session.close(CloseStatus.POLICY_VIOLATION);}catch(IOException ignored){}}
 }
}
