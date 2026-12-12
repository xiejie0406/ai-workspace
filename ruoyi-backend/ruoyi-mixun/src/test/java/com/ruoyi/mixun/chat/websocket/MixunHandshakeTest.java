package com.ruoyi.mixun.chat.websocket;

import com.ruoyi.mixun.security.UserTokenOperator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistration;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import java.net.URI;
import java.util.HashMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MixunHandshakeTest {
    @Test void defaultOriginAllowlistIncludesLocalH5PortWithoutWildcard() {
        var parameter=MixunWebSocketConfiguration.class.getConstructors()[0].getParameters()[3];
        String expression=parameter.getAnnotation(org.springframework.beans.factory.annotation.Value.class).value();
        String defaults=expression.substring(expression.indexOf(':')+1,expression.length()-1);
        WebSocketHandlerRegistry registry=mock(WebSocketHandlerRegistry.class);WebSocketHandlerRegistration registration=mock(WebSocketHandlerRegistration.class);
        when(registry.addHandler(handler,"/mixun/ws")).thenReturn(registration);when(registration.setAllowedOrigins(any(String[].class))).thenReturn(registration);
        new MixunWebSocketConfiguration(handler,tokens,messages,defaults).registerWebSocketHandlers(registry);
        ArgumentCaptor<String[]> capture=ArgumentCaptor.forClass(String[].class);verify(registration).setAllowedOrigins(capture.capture());
        var values=java.util.Arrays.asList(capture.getValue());assertTrue(values.contains("http://127.0.0.1:9096"));assertTrue(values.contains("http://localhost:9096"));assertFalse(values.contains("*"));
    }
    private final UserTokenOperator tokens=mock(UserTokenOperator.class);
    private final ChatMessageService messages=mock(ChatMessageService.class);
    private final MixunSocketHandler handler=mock(MixunSocketHandler.class);
    private HandshakeInterceptor interceptor() {
        WebSocketHandlerRegistry registry=mock(WebSocketHandlerRegistry.class);
        WebSocketHandlerRegistration registration=mock(WebSocketHandlerRegistration.class);
        when(registry.addHandler(handler,"/mixun/ws")).thenReturn(registration);when(registration.setAllowedOrigins(any(String[].class))).thenReturn(registration);
        new MixunWebSocketConfiguration(handler,tokens,messages,"http://localhost:5173").registerWebSocketHandlers(registry);
        ArgumentCaptor<HandshakeInterceptor> capture=ArgumentCaptor.forClass(HandshakeInterceptor.class);verify(registration).addInterceptors(capture.capture());return capture.getValue();
    }
    private ServerHttpRequest request(String uri) {
        ServerHttpRequest request=mock(ServerHttpRequest.class);when(request.getHeaders()).thenReturn(new HttpHeaders());when(request.getURI()).thenReturn(URI.create(uri));return request;
    }
    @Test void rejectsMissingToken()throws Exception {
        ServerHttpResponse response=mock(ServerHttpResponse.class);HashMap<String,Object> attrs=new HashMap<>();
        assertFalse(interceptor().beforeHandshake(request("http://localhost/mixun/ws"),response,handler,attrs));verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);assertTrue(attrs.isEmpty());
    }
    @Test void supportsEncodedH5TokenAndBindsServerIdentity()throws Exception {
        when(tokens.getUidByToken("a+b==")).thenReturn(7L);HashMap<String,Object> attrs=new HashMap<>();
        assertTrue(interceptor().beforeHandshake(request("http://localhost/mixun/ws?token=a%2Bb%3D%3D"),mock(ServerHttpResponse.class),handler,attrs));assertEquals(7L,attrs.get("mixun.uid"));verify(messages).assertConnectionAllowed(7L);
    }
    @Test void disabledAccountCannotEstablishSocket()throws Exception {
        when(tokens.getUidByToken("valid")).thenReturn(7L);doThrow(new IllegalArgumentException("账号不可用")).when(messages).assertConnectionAllowed(7L);
        ServerHttpResponse response=mock(ServerHttpResponse.class);HashMap<String,Object> attrs=new HashMap<>();
        assertFalse(interceptor().beforeHandshake(request("http://localhost/mixun/ws?token=valid"),response,handler,attrs));verify(response).setStatusCode(HttpStatus.FORBIDDEN);assertTrue(attrs.isEmpty());
    }
}
