package com.ruoyi.mixun.chat.websocket;

import com.ruoyi.mixun.integration.MixunEnabled;
import com.ruoyi.mixun.security.UserTokenOperator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 复用若依HTTP容器与端口；不再启动独立Netty监听服务。 */
@Configuration
@EnableWebSocket
@EnableScheduling
@MixunEnabled
public class MixunWebSocketConfiguration implements WebSocketConfigurer {
    private final MixunSocketHandler handler;
    private final UserTokenOperator tokens;
    private final ChatMessageService messages;
    private final String[] origins;
    public MixunWebSocketConfiguration(MixunSocketHandler handler, UserTokenOperator tokens,ChatMessageService messages,
        @Value("${mixun.websocket.allowed-origins:http://localhost:9096,http://127.0.0.1:9096,http://localhost:5173,http://127.0.0.1:5173,http://localhost:8080,http://127.0.0.1:8080,https://servicewechat.com}") String origins) {
        this.handler=handler; this.tokens=tokens;this.messages=messages; this.origins=origins.split(",");
    }

    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/mixun/ws").setAllowedOrigins(origins).addInterceptors(new HandshakeInterceptor() {
            @Override public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                WebSocketHandler ws, Map<String,Object> attrs) {
                String token=request.getHeaders().getFirst("X-App-Token");
                if (token==null || token.isBlank()) {
                    token=request.getHeaders().getFirst("Authorization");
                    if (token!=null && token.startsWith("Bearer ")) token=token.substring(7);
                }
                if (token==null || token.isBlank()) {
                    token=UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams().getFirst("token");
                    if(token!=null)token=UriUtils.decode(token,StandardCharsets.UTF_8);
                }
                if (token==null || token.isBlank() || token.length()>4096) { response.setStatusCode(HttpStatus.UNAUTHORIZED); return false; }
                try {
                    Long uid=tokens.getUidByToken(token);
                    if (uid==null || uid<=0) { response.setStatusCode(HttpStatus.UNAUTHORIZED); return false; }
                    messages.assertConnectionAllowed(uid);
                    attrs.put("mixun.uid",uid); attrs.put("mixun.token",token); return true;
                } catch (IllegalArgumentException ex) {response.setStatusCode(HttpStatus.FORBIDDEN);return false;}
                catch (RuntimeException ex) { response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE); return false; }
            }
            @Override public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler ws, Exception ex) {}
        });
    }
}
