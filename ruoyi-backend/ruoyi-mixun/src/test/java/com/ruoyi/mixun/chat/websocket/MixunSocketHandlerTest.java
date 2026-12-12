package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.chat.service.impl.UserOnlineServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MixunSocketHandlerTest {
    private final UserTokenOperator tokens=mock(UserTokenOperator.class);
    private final ChatMessageService messages=mock(ChatMessageService.class);
    private final ChatDeliveryStore deliveries=mock(ChatDeliveryStore.class);
    private final UserOnlineServiceImpl online=mock(UserOnlineServiceImpl.class);
    private final MixunSocketHandler handler=new MixunSocketHandler(tokens,messages,deliveries,online);

    private WebSocketSession connect()throws Exception {
        WebSocketSession session=mock(WebSocketSession.class);
        when(session.getId()).thenReturn("socket-1");when(session.isOpen()).thenReturn(true);
        when(session.getAttributes()).thenReturn(new HashMap<>(java.util.Map.of("mixun.uid",1L,"mixun.token","test-token")));
        when(tokens.getUidByToken("test-token")).thenReturn(1L);when(deliveries.pending(1L)).thenReturn(List.of());
        handler.afterConnectionEstablished(session);return session;
    }
    @Test void sendsAcceptanceOnlyAfterSuccessfulBusinessReturn()throws Exception {
        WebSocketSession session=connect();JSONObject envelope=JSONObject.of("msgId","message-1","id",11L);
        when(messages.accept(eq(1L),any())).thenReturn(new ChatMessageService.Accepted(envelope,Set.of(1L)));
        handler.handleTextMessage(session,new TextMessage("{\"type\":\"privateChat\",\"uid\":1,\"msgId\":\"message-1\"}"));
        ArgumentCaptor<TextMessage> sent=ArgumentCaptor.forClass(TextMessage.class);verify(session).sendMessage(sent.capture());
        JSONObject ack=JSON.parseObject(sent.getValue().getPayload());assertEquals("ack",ack.getString("type"));assertEquals("message-1",ack.getString("msgId"));assertEquals(11L,ack.getLong("id"));
    }
    @Test void businessFailureSendsErrorInsteadOfFalseSuccess()throws Exception {
        WebSocketSession session=connect();when(messages.accept(eq(1L),any())).thenThrow(new IllegalArgumentException("余额不足"));
        handler.handleTextMessage(session,new TextMessage("{\"type\":\"privateChat\",\"uid\":1,\"msgId\":\"message-1\"}"));
        ArgumentCaptor<TextMessage> sent=ArgumentCaptor.forClass(TextMessage.class);verify(session).sendMessage(sent.capture());
        JSONObject response=JSON.parseObject(sent.getValue().getPayload());assertEquals("error",response.getString("type"));assertEquals("message-1",response.getString("msgId"));
    }
    @Test void rejectsForgedUidBeforeBusinessDispatch()throws Exception {
        WebSocketSession session=connect();handler.handleTextMessage(session,new TextMessage("{\"type\":\"privateChat\",\"uid\":9,\"msgId\":\"message-1\"}"));
        verify(messages,never()).accept(anyLong(),any());
    }
    @Test void acknowledgementIsBoundToAuthenticatedRecipient()throws Exception {
        WebSocketSession session=connect();handler.handleTextMessage(session,new TextMessage("{\"type\":\"ack\",\"deliveryId\":44}"));
        verify(deliveries).acknowledge(1L,44L);
        ArgumentCaptor<TextMessage> sent=ArgumentCaptor.forClass(TextMessage.class);verify(session).sendMessage(sent.capture());assertEquals("error",JSON.parseObject(sent.getValue().getPayload()).getString("type"));
    }
}
