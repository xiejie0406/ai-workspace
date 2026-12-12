package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.api.NearbyTalkApi;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.NearbyTalkCommentDelParam;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.redisson.api.RedissonClient;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class NearbyCommentDeletionTest {
    static class LocalTransaction extends AbstractPlatformTransactionManager {
        int commits,rollbacks;
        protected Object doGetTransaction(){return new Object();}
        protected void doBegin(Object tx,TransactionDefinition definition){}
        protected void doCommit(DefaultTransactionStatus status){commits++;}
        protected void doRollback(DefaultTransactionStatus status){rollbacks++;}
    }
    NearbyTalkApi api;INearbyTalkCommentService comments;INearbyTalkService talks;INearbyTalkMsgService notifications;
    LocalTransaction transaction;RedissonClient redis;
    @BeforeEach void setup(){
        var target=new NearbyTalkApi();comments=mock(INearbyTalkCommentService.class);talks=mock(INearbyTalkService.class);notifications=mock(INearbyTalkMsgService.class);
        var users=mock(IUserService.class);when(users.getUidByToken("B")).thenReturn(4364L);redis=mock(RedissonClient.class,RETURNS_DEEP_STUBS);
        ReflectionTestUtils.setField(target,"userService",users);ReflectionTestUtils.setField(target,"nearbyTalkCommentService",comments);
        ReflectionTestUtils.setField(target,"nearbyTalkService",talks);ReflectionTestUtils.setField(target,"nearbyTalkMsgService",notifications);ReflectionTestUtils.setField(target,"redissonClient",redis);
        var comment=new NearbyTalkComment();comment.setId(257L);comment.setUid(4364L);comment.setTalkId(271L);
        when(comments.getOne(any(Wrapper.class))).thenReturn(comment);var talk=new NearbyTalk();talk.setId(271L);talk.setCommentNum(1L);
        when(talks.getOne(any(Wrapper.class))).thenReturn(talk);
        transaction=new LocalTransaction();var beans=new DefaultListableBeanFactory();beans.registerSingleton("mixunTransactionManager",transaction);
        var interceptor=new TransactionInterceptor();interceptor.setTransactionManager(transaction);interceptor.setBeanFactory(beans);
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        var proxy=new ProxyFactory(target);proxy.setProxyTargetClass(true);proxy.addAdvice(interceptor);api=(NearbyTalkApi)proxy.getProxy();
    }
    NearbyTalkCommentDelParam body(){var p=new NearbyTalkCommentDelParam();p.setId(257L);return p;}
    @Test void failedOrForeignRemovalNeverReportsSuccessOrChangesCounters(){
        assertNotEquals(0,api.commentDel(Map.of("x-app-token","B"),body()).getCode());
        verify(talks,never()).update(any(Wrapper.class));verifyNoInteractions(notifications,redis);
        var query=ArgumentCaptor.forClass(Wrapper.class);verify(comments).remove(query.capture());
        var wrapper=(com.baomidou.mybatisplus.core.conditions.AbstractWrapper<?,?,?>)query.getValue();
        assertTrue(wrapper.getSqlSegment().contains("uid ="));assertTrue(wrapper.getParamNameValuePairs().containsValue(4364L));
        when(comments.getOne(any(Wrapper.class))).thenReturn(null);
        assertNotEquals(0,api.commentDel(Map.of("x-app-token","B"),body()).getCode());
        verify(comments,times(1)).remove(any(Wrapper.class));
    }
    @Test void counterFailureRollsBackTheSameNamedTransaction(){
        when(comments.remove(any(Wrapper.class))).thenReturn(true);
        assertThrows(RuntimeException.class,()->api.commentDel(Map.of("x-app-token","B"),body()));
        assertEquals(1,transaction.rollbacks);assertEquals(0,transaction.commits);verifyNoInteractions(notifications,redis);
    }
    @Test void notificationFailureAlsoRollsBackInsteadOfLeavingPartialDeletion(){
        when(comments.remove(any(Wrapper.class))).thenReturn(true);when(talks.update(any(Wrapper.class))).thenReturn(true);
        when(notifications.count(any(Wrapper.class))).thenReturn(1L);
        assertThrows(RuntimeException.class,()->api.commentDel(Map.of("x-app-token","B"),body()));
        assertEquals(1,transaction.rollbacks);assertEquals(0,transaction.commits);verify(notifications).remove(any(Wrapper.class));verifyNoInteractions(redis);
    }
    @Test void noExistingNotificationIsValidAndSuccessfulCountChangeCommits(){
        when(comments.remove(any(Wrapper.class))).thenReturn(true);when(talks.update(any(Wrapper.class))).thenReturn(true);
        assertEquals(0,api.commentDel(Map.of("x-app-token","B"),body()).getCode());
        assertEquals(1,transaction.commits);assertEquals(0,transaction.rollbacks);verify(notifications,never()).remove(any(Wrapper.class));
        var counter=ArgumentCaptor.forClass(Wrapper.class);verify(talks).update(counter.capture());
        assertTrue(((com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<?>)counter.getValue()).getSqlSet().contains("comment_num = comment_num - 1"));
    }
}
