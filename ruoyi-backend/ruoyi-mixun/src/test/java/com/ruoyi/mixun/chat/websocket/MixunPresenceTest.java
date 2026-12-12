package com.ruoyi.mixun.chat.websocket;
import com.ruoyi.mixun.api.ChatMsgApi;
import com.ruoyi.mixun.chat.service.impl.UserOnlineServiceImpl;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.vo.business.ChatGroupParam;
import org.junit.jupiter.api.Test;
import org.redisson.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class MixunPresenceTest {
    final UserTokenOperator tokens=mock(UserTokenOperator.class);
    final ChatMessageService messages=mock(ChatMessageService.class);
    final ChatDeliveryStore deliveries=mock(ChatDeliveryStore.class);
    final UserOnlineServiceImpl legacy=mock(UserOnlineServiceImpl.class);
    final MixunSocketHandler handler=new MixunSocketHandler(tokens,messages,deliveries,legacy);
    WebSocketSession socket(long uid,String id) {
        var s=mock(WebSocketSession.class);when(s.getId()).thenReturn(id);when(s.isOpen()).thenReturn(true);
        when(s.getAttributes()).thenReturn(new HashMap<>(Map.of("mixun.uid",uid,"mixun.token","token-"+uid)));
        when(tokens.getUidByToken("token-"+uid)).thenReturn(uid);when(deliveries.pending(uid)).thenReturn(List.of());return s;
    }
    @Test void memberOrLegacyOnlineValueCannotCreateAConnection() {
        when(legacy.isOnline(4363L)).thenReturn(true);socket(4363L,"not-registered");
        assertFalse(handler.isOnline(4363L));verify(tokens,never()).getUidByToken(anyString());verifyNoInteractions(messages);
        verify(legacy,never()).isOnline(4363L);
    }
    @Test void actualConnectionHeartbeatExpiryAndRecoveryUseTheSameSessionTruth() throws Exception {
        var s=socket(4363L,"a");handler.afterConnectionEstablished(s);assertTrue(handler.isOnline(4363L));
        Map<String,Long> last=(Map<String,Long>)ReflectionTestUtils.getField(handler,"lastSeen");last.put("a",System.currentTimeMillis()-90_001);
        clearInvocations(tokens,messages);assertFalse(handler.isOnline(4363L));verifyNoInteractions(tokens,messages);
        handler.handleTextMessage(s,new TextMessage("{\"type\":\"heartbeat\"}"));assertTrue(handler.isOnline(4363L));
        when(s.isOpen()).thenReturn(false);clearInvocations(tokens,messages);assertFalse(handler.isOnline(4363L));verifyNoInteractions(tokens,messages);
    }
    @Test void tokenRotationExpirationAndDisabledAccountsCannotStayOnline() throws Exception {
        var s=socket(4363L,"a");handler.afterConnectionEstablished(s);
        when(tokens.getUidByToken("token-4363")).thenReturn(null);assertFalse(handler.isOnline(4363L));
        when(tokens.getUidByToken("token-4363")).thenReturn(4364L);assertFalse(handler.isOnline(4363L));
        when(tokens.getUidByToken("token-4363")).thenReturn(4363L);doThrow(new IllegalArgumentException("停用样本")).when(messages).assertConnectionAllowed(4363L);
        assertFalse(handler.isOnline(4363L));
    }
    @Test void multipleConnectionsCountOneMemberAndClosingOneDoesNotDisconnectTheOther() throws Exception {
        var a=socket(4363L,"a");var b=socket(4363L,"b");handler.afterConnectionEstablished(a);handler.afterConnectionEstablished(b);
        handler.afterConnectionClosed(a,CloseStatus.NORMAL);assertTrue(handler.isOnline(4363L));
        handler.afterConnectionClosed(b,CloseStatus.NORMAL);assertFalse(handler.isOnline(4363L));
    }
    @Test void failedConnectionInitializationCannotBecomeOnline() throws Exception {
        var s=socket(4363L,"a");doThrow(new IllegalStateException("store unavailable")).when(deliveries).reconnect(4363L);
        handler.afterConnectionEstablished(s);assertFalse(handler.isOnline(4363L));verify(s).close(any(CloseStatus.class));
    }
    @Test void existingGroupOnlineInterfaceDelegatesTheSameLiveSessionTruth() throws Exception {
        var query=new com.ruoyi.mixun.service.business.impl.UserOnlineServiceImpl(handler);
        assertFalse(query.isOnline("4363"));assertFalse(query.isOnline(null));assertFalse(query.isOnline("invalid"));
        var s=socket(4363L,"a");handler.afterConnectionEstablished(s);assertTrue(query.isOnline("4363"));
        handler.afterConnectionClosed(s,CloseStatus.NORMAL);assertFalse(query.isOnline("4363"));
    }
    @Test void circleAndNearbyCountsIntersectActualLiveConnectionsAndDeduplicateMembership() throws Exception {
        var api=new ChatMsgApi();var redis=mock(RedissonClient.class);RMap<String,List<String>> circle=mock(RMap.class),nearby=mock(RMap.class);
        when(redis.<String,List<String>>getMap(RedisKeys.CIRCLE_ID_USER_ID_MAP)).thenReturn(circle);
        when(redis.<String,List<String>>getMap(RedisKeys.NEARBY_ID_USER_ID_MAP)).thenReturn(nearby);
        ReflectionTestUtils.setField(api,"redissonClient",redis);ReflectionTestUtils.setField(api,"socketPresence",handler);
        when(circle.get("66713")).thenReturn(List.of("4363","04363","4363","4364","invalid","0"));
        when(nearby.get("66713")).thenReturn(List.of("4364"));
        var p=new ChatGroupParam();p.setGroupId(66713);
        assertEquals(0,api.circleOnlineUser(Map.of(),p).getData());
        var a=socket(4363L,"a");handler.afterConnectionEstablished(a);
        var a2=socket(4363L,"a2");handler.afterConnectionEstablished(a2);
        assertEquals(1,api.circleOnlineUser(Map.of(),p).getData());assertEquals(0,api.nearbyOnlineUser(Map.of(),p).getData());
        var b=socket(4364L,"b");handler.afterConnectionEstablished(b);
        assertEquals(2,api.circleOnlineUser(Map.of(),p).getData());assertEquals(1,api.nearbyOnlineUser(Map.of(),p).getData());
        handler.afterConnectionClosed(b,CloseStatus.NORMAL);assertEquals(1,api.circleOnlineUser(Map.of(),p).getData());
        when(circle.get("66713")).thenReturn(List.of("99991","99992"));clearInvocations(tokens,messages);
        assertEquals(0,api.circleOnlineUser(Map.of(),p).getData());verifyNoInteractions(tokens,messages);
        verify(redis,never()).getMapCache(anyString());
    }
}
