package com.ruoyi.mixun.verification;

import com.ruoyi.mixun.chat.service.impl.UserOnlineServiceImpl;
import com.ruoyi.mixun.chat.websocket.ChatDeliveryStore;
import com.ruoyi.mixun.chat.websocket.ChatMessageService;
import com.ruoyi.mixun.chat.websocket.MixunSocketHandler;
import com.ruoyi.mixun.security.UserTokenOperator;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class MixunDeliveryConcurrencyTest {
    @Test
    void blockedRecipientDoesNotBlockAnotherRecipient() throws Exception {
        var tokens = mock(UserTokenOperator.class);
        var messages = mock(ChatMessageService.class);
        var delivery = mock(ChatDeliveryStore.class);
        var online = mock(UserOnlineServiceImpl.class);
        var handler = new MixunSocketHandler(tokens, messages, delivery, online);
        handler.afterConnectionEstablished(session(1));
        handler.afterConnectionEstablished(session(2));
        var blocked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var otherDelivered = new CountDownLatch(1);
        when(delivery.pending(1)).thenAnswer(call -> {
            blocked.countDown();
            assertTrue(release.await(10, TimeUnit.SECONDS));
            return List.of();
        });
        when(delivery.pending(2)).thenAnswer(call -> {
            otherDelivered.countDown();
            return List.of();
        });
        var workers = Executors.newFixedThreadPool(2);
        try {
            var first = workers.submit(() -> handler.drain(1));
            assertTrue(blocked.await(5, TimeUnit.SECONDS), "第一位会员必须进入阻塞场景");
            var second = workers.submit(() -> handler.drain(2));
            assertTrue(otherDelivered.await(3, TimeUnit.SECONDS), "慢会员不能阻塞其他会员的投递");
            second.get(3, TimeUnit.SECONDS);
            release.countDown();
            first.get(3, TimeUnit.SECONDS);
        } finally {
            release.countDown();
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private WebSocketSession session(long uid) {
        var session = mock(WebSocketSession.class);
        var attributes = new HashMap<String, Object>();
        attributes.put("mixun.uid", uid);
        attributes.put("mixun.token", "test-token-" + uid);
        when(session.getId()).thenReturn("session-" + uid);
        when(session.getAttributes()).thenReturn(attributes);
        when(session.isOpen()).thenReturn(true);
        return session;
    }
}
