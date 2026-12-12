package com.ruoyi.mixun.chat.websocket;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 只验证协议身份、幂等、成员和余额拒绝边界；真实数据库原子性另需联机验证。 */
class ChatMessageServiceTest {
    private final IMessageSyncService messages=mock(IMessageSyncService.class);
    private final IChatGroupMessageService groupMessages=mock(IChatGroupMessageService.class);
    private final IChatGroupUserService members=mock(IChatGroupUserService.class);
    private final IChatGroupService groups=mock(IChatGroupService.class);
    private final IChatUserListService conversations=mock(IChatUserListService.class);
    private final IUserinfoService profiles=mock(IUserinfoService.class);
    private final IUserWalletBalanceService wallet=mock(IUserWalletBalanceService.class);
    private final ChatDeliveryStore deliveries=mock(ChatDeliveryStore.class);
    private final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    private final RedissonClient redis=mock(RedissonClient.class);
    @SuppressWarnings("unchecked") private final ObjectProvider<NearbyRoomLocator> locator=mock(ObjectProvider.class);
    private final ChatMessageService service=new ChatMessageService(messages,groupMessages,members,groups,conversations,profiles,wallet,deliveries,jdbc,redis,locator);

    @BeforeEach @SuppressWarnings({"unchecked","rawtypes"}) void setup() {
        doReturn(List.of(1L)).when(jdbc).query(eq("SELECT uid FROM w_user WHERE uid=? FOR UPDATE"),any(RowMapper.class),eq(1L));
        doReturn(List.of(1L,2L)).when(jdbc).query(eq("SELECT uid FROM w_user WHERE uid IN (?,?) ORDER BY uid FOR UPDATE"),any(RowMapper.class),eq(1L),eq(2L));
        when(jdbc.queryForList("SELECT status,gag_status FROM w_user WHERE uid=?",1L)).thenReturn(List.of(Map.of("status",0,"gag_status",0)));
        when(jdbc.queryForObject("SELECT COUNT(*) FROM w_user WHERE uid=?",Long.class,2L)).thenReturn(1L);
        when(conversations.saveOrUpdate(any())).thenReturn(true);
        doAnswer(invocation->{MessageSync row=invocation.getArgument(0);row.setId(31L);return true;}).when(messages).save(any(MessageSync.class));
    }
    private JSONObject message() {
        return JSONObject.of("type","privateChat","uid",1L,"toUid",2L,"msgId","client-1","msgType",1,"optype",1,"chatType",1,"msgContent","测试文本");
    }
    @Test void rejectsForgedSenderBeforeAnyWrite() {
        JSONObject request=message();request.put("uid",99L);
        assertThrows(IllegalArgumentException.class,()->service.accept(1L,request));
        verifyNoInteractions(jdbc,wallet,messages,deliveries);
    }
    @Test void acceptsClientActualOptypeAndCommitsSenderAndRecipientDeliveries() throws Exception {
        ChatMessageService.Accepted accepted=service.accept(1L,message());
        assertEquals(31L,accepted.envelope().getLong("id"));assertEquals(1,accepted.envelope().getIntValue("opType"));
        assertEquals(java.util.Set.of(1L,2L),accepted.recipients());
        verify(wallet,never()).aggregatePayment(anyLong(),anyInt(),anyString(),anyInt());
        verify(deliveries).recordRequest(eq("1:client-1"),anyString(),eq(1L),any());
        verify(deliveries).append("1:client-1",1L);
        verify(deliveries).append("1:client-1",2L);
    }
    @Test void insufficientBalanceRejectsWithoutSavingMessageOrDelivery() throws Exception {
        when(messages.count(any())).thenReturn(1L);
        when(wallet.aggregatePayment(1L,2,"聊天消耗",21)).thenReturn(0);
        assertThrows(IllegalArgumentException.class,()->service.accept(1L,message()));
        verify(messages,never()).save(any(MessageSync.class));verify(deliveries,never()).append(anyString(),anyLong());
    }
    @Test void duplicateReturnsSameBusinessRecordWithoutSecondChargeOrInsert() throws Exception {
        ChatMessageService.Accepted first=service.accept(1L,message());
        org.mockito.ArgumentCaptor<String> hash=org.mockito.ArgumentCaptor.forClass(String.class);
        verify(deliveries).recordRequest(eq("1:client-1"),hash.capture(),eq(1L),any());
        when(deliveries.findRequest("1:client-1",1L)).thenReturn(new ChatDeliveryStore.StoredRequest(hash.getValue(),first.envelope()));
        ChatMessageService.Accepted second=service.accept(1L,message());
        assertEquals(first.envelope().getLong("id"),second.envelope().getLong("id"));
        verify(messages,times(1)).save(any(MessageSync.class));verify(wallet,never()).aggregatePayment(anyLong(),anyInt(),anyString(),anyInt());
    }
    @Test void reusedMessageIdWithDifferentContentIsRejected() throws Exception {
        when(deliveries.findRequest("1:client-1",1L)).thenReturn(new ChatDeliveryStore.StoredRequest("different-hash",JSONObject.of("id",31L)));
        assertThrows(IllegalArgumentException.class,()->service.accept(1L,message()));verify(messages,never()).save(any(MessageSync.class));
    }
    @Test void nonMemberCannotWriteGroup() {
        ChatGroup group=new ChatGroup();group.setId(3L);group.setStatus(0);when(groups.getById(3L)).thenReturn(group);
        JSONObject request=message();request.put("type","groupChat");request.put("groupId",3L);
        assertThrows(IllegalArgumentException.class,()->service.accept(1L,request));
        verify(groupMessages,never()).save(any(ChatGroupMessage.class));verifyNoInteractions(wallet);
    }
}
