package com.ruoyi.mixun.integration;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.mixun.api.ChatMsgApi;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.ChatMsgLikeParam;
import org.junit.jupiter.api.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 真实事务代理配合可回滚模拟资源；不接真实 MySQL/Redis，不构造第二套圈成员规则。 */
class CircleMessageLikeAtomicityTest {
    ChatMsgApi api; IMessageSyncService messages; IUserMessageLikesService likes;
    List<UserMessageLikes> rows=new ArrayList<>(); MessageSync message;String fail="";int commits,rollbacks;
    class LocalTransaction extends AbstractPlatformTransactionManager {
        int count;List<UserMessageLikes> saved;
        protected Object doGetTransaction(){return new Object();}
        protected void doBegin(Object tx,TransactionDefinition d){count=message.getLikeNum()==null?0:message.getLikeNum();saved=new ArrayList<>(rows);}
        protected void doCommit(DefaultTransactionStatus s){commits++;}
        protected void doRollback(DefaultTransactionStatus s){rollbacks++;message.setLikeNum(count);rows=saved;}
    }
    @BeforeEach void setup(){
        var target=new ChatMsgApi();var users=mock(IUserService.class);when(users.getUidByToken("A")).thenReturn(4363L);
        messages=mock(IMessageSyncService.class);likes=mock(IUserMessageLikesService.class);
        ReflectionTestUtils.setField(target,"userService",users);ReflectionTestUtils.setField(target,"messageSyncService",messages);ReflectionTestUtils.setField(target,"userMessageLikesService",likes);
        message=new MessageSync();message.setId(5962L);message.setMsgId("circle-like-fixture");message.setChatType(4L);message.setGroupId(66713L);message.setFromUid(4364L);message.setLikeNum(0);
        when(messages.getOne(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);NearbyPaidLikeAtomicityTest.lockSql(q);assertEquals(message.getMsgId(),NearbyPaidLikeAtomicityTest.parameter(q,"msg_id"));return message;});
        when(likes.list(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);NearbyPaidLikeAtomicityTest.lockSql(q);assertEquals(4363L,NearbyPaidLikeAtomicityTest.parameter(q,"uid"));assertEquals(message.getMsgId(),NearbyPaidLikeAtomicityTest.parameter(q,"message_id"));return new ArrayList<>(rows);});
        when(likes.save(any(UserMessageLikes.class))).thenAnswer(i->{if(fail.equals("save"))return false;rows.add(i.getArgument(0));return true;});
        when(messages.update(any(Wrapper.class))).thenAnswer(i->{if(fail.equals("counter"))return false;Wrapper<?> q=i.getArgument(0);assertEquals(5962L,NearbyPaidLikeAtomicityTest.parameter(q,"id"));assertEquals("like_num = COALESCE(like_num, 0) + 1",((UpdateWrapper<?>)q).getSqlSet());message.setLikeNum((message.getLikeNum()==null?0:message.getLikeNum())+1);return true;});
        var transaction=new LocalTransaction();var beans=new DefaultListableBeanFactory();beans.registerSingleton("mixunTransactionManager",transaction);
        var advice=new TransactionInterceptor();advice.setBeanFactory(beans);advice.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        var proxy=new ProxyFactory(target);proxy.setProxyTargetClass(true);proxy.addAdvice(advice);api=(ChatMsgApi)proxy.getProxy();
    }
    int request() throws Exception {var p=new ChatMsgLikeParam();p.setMsgId("circle-like-fixture");return api.likeMsg(Map.of("x-app-token","A"),p).getCode();}
    @Test void ordinaryPublicCircleLikeCommitsAndDuplicateNeverChangesCount() throws Exception {
        assertEquals(0,request());assertEquals(1,rows.size());assertEquals(66713L,rows.get(0).getCircleId());assertEquals(4363L,rows.get(0).getUid());assertEquals(1,message.getLikeNum());assertEquals(1,commits);
        assertNotEquals(0,request());assertEquals(1,rows.size());assertEquals(1,message.getLikeNum());
    }
    @Test void failedRecordNeverUpdatesCounterAndRollsBack(){fail="save";assertThrows(RuntimeException.class,()->request());assertTrue(rows.isEmpty());assertEquals(0,message.getLikeNum());assertEquals(1,rollbacks);assertEquals(0,commits);verify(messages,never()).update(any(Wrapper.class));}
    @Test void counterFailureRollsBackPreviouslySavedLike(){fail="counter";assertThrows(RuntimeException.class,()->request());assertTrue(rows.isEmpty());assertEquals(0,message.getLikeNum());assertEquals(1,rollbacks);assertEquals(0,commits);}
    @Test void ownOrNonCircleMessagesAreRejectedBeforeAnyWrite() throws Exception {
        message.setFromUid(4363L);assertNotEquals(0,request());message.setFromUid(4364L);message.setChatType(1L);assertNotEquals(0,request());verifyNoInteractions(likes);verify(messages,never()).update(any(Wrapper.class));
    }
    @Test void legacyNullCounterCanReceiveFirstLike() throws Exception {message.setLikeNum(null);assertEquals(0,request());assertEquals(1,message.getLikeNum());}
}
