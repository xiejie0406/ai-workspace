package com.ruoyi.mixun.integration;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.mixun.api.NearbyTalkApi;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.business.impl.UserWalletBalanceServiceImpl;
import com.ruoyi.mixun.vo.business.NearbyTalkLikeShareParam;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 真 Spring 事务代理 + 真 aggregatePayment；资源为可回滚内存夹具，不冒充 MySQL 并发验证。 */
class NearbyPaidLikeAtomicityTest {
    static final long A=4363L,B=4364L,C=4365L;
    NearbyTalkApi api; INearbyTalkService talks; INearbyTalkLikeShareService likes;
    INearbyTalkMsgService notices; IUserWalletBalanceService wallets; UserWalletLogDao logs;
    UserWalletBalanceMapper walletMapper; MixunTalkVisibility visibility;
    Map<Long,UserWalletBalance> balances=new HashMap<>(); Map<Long,NearbyTalk> posts=new HashMap<>();
    List<UserWalletLog> ledger=new ArrayList<>(); List<NearbyTalkLikeShare> rows=new ArrayList<>();
    List<NearbyTalkMsg> messages=new ArrayList<>(); List<String> locks=new ArrayList<>();
    String fail=""; int begin,commit,rollback;

    static <T> T copy(T value,java.util.function.Supplier<T> factory){T result=factory.get();BeanUtils.copyProperties(value,result);return result;}
    static Object parameter(Wrapper<?> query,String column){
        AbstractWrapper<?,?,?> w=(AbstractWrapper<?,?,?>)query;
        String sql=w.getSqlSegment();
        if(w instanceof UpdateWrapper<?> u)sql+=" "+u.getSqlSet();
        var match=Pattern.compile("\\b"+column+"\\s*=\\s*#\\{[^}]+\\.(MPGENVAL\\d+)\\}").matcher(sql);
        assertTrue(match.find(),sql);return w.getParamNameValuePairs().get(match.group(1));
    }
    static void lockSql(Wrapper<?> w){assertTrue(w.getSqlSegment().endsWith("FOR UPDATE"),w.getSqlSegment());}

    class MemoryTransaction extends AbstractPlatformTransactionManager {
        class Resource implements SmartTransactionObject {boolean active,rollbackOnly;Map<Long,UserWalletBalance> savedBalances;Map<Long,NearbyTalk> savedPosts;
            List<UserWalletLog> savedLedger;List<NearbyTalkLikeShare> savedRows;List<NearbyTalkMsg> savedMessages;
            public boolean isRollbackOnly(){return rollbackOnly;}}
        final Resource resource=new Resource();
        protected Object doGetTransaction(){return resource;}
        protected boolean isExistingTransaction(Object tx){return ((Resource)tx).active;}
        protected void doBegin(Object tx,TransactionDefinition definition){
            begin++;resource.active=true;resource.rollbackOnly=false;resource.savedBalances=new HashMap<>();resource.savedPosts=new HashMap<>();
            balances.forEach((id,w)->resource.savedBalances.put(id,copy(w,UserWalletBalance::new)));
            posts.forEach((id,p)->resource.savedPosts.put(id,copy(p,NearbyTalk::new)));
            resource.savedLedger=new ArrayList<>(ledger);resource.savedRows=new ArrayList<>(rows);resource.savedMessages=new ArrayList<>(messages);
        }
        protected void doCommit(DefaultTransactionStatus s){commit++;}
        protected void doSetRollbackOnly(DefaultTransactionStatus s){resource.rollbackOnly=true;}
        protected void doRollback(DefaultTransactionStatus s){rollback++;balances=resource.savedBalances;posts=resource.savedPosts;
            ledger=resource.savedLedger;rows=resource.savedRows;messages=resource.savedMessages;}
        protected void doCleanupAfterCompletion(Object tx){resource.active=false;}
    }
    MemoryTransaction transaction;
    @SuppressWarnings("unchecked") <T> T proxy(T target){
        var beans=new DefaultListableBeanFactory();beans.registerSingleton("mixunTransactionManager",transaction);
        var advice=new TransactionInterceptor();advice.setBeanFactory(beans);advice.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        var proxy=new ProxyFactory(target);proxy.setProxyTargetClass(true);proxy.addAdvice(advice);return (T)proxy.getProxy();
    }
    @BeforeEach void setup() throws Exception {
        transaction=new MemoryTransaction();var target=new NearbyTalkApi();var users=mock(IUserService.class);
        when(users.getUidByToken(anyString())).thenAnswer(i->Long.valueOf(i.getArgument(0,String.class)));
        talks=mock(INearbyTalkService.class);likes=mock(INearbyTalkLikeShareService.class);notices=mock(INearbyTalkMsgService.class);
        wallets=mock(IUserWalletBalanceService.class);logs=mock(UserWalletLogDao.class);walletMapper=mock(UserWalletBalanceMapper.class);
        visibility=mock(MixunTalkVisibility.class);when(visibility.canView(any(),anyLong())).thenAnswer(i->{NearbyTalk p=i.getArgument(0);return p!=null&&!Integer.valueOf(1).equals(p.getOnlyOneself());});
        ReflectionTestUtils.setField(target,"userService",users);ReflectionTestUtils.setField(target,"nearbyTalkService",talks);
        ReflectionTestUtils.setField(target,"nearbyTalkLikeShareService",likes);ReflectionTestUtils.setField(target,"nearbyTalkMsgService",notices);
        ReflectionTestUtils.setField(target,"userWalletBalanceService",wallets);ReflectionTestUtils.setField(target,"walletLogDao",logs);ReflectionTestUtils.setField(target,"talkVisibility",visibility);
        var debit=new UserWalletBalanceServiceImpl();ReflectionTestUtils.setField(debit,"userWalletBalanceMapper",walletMapper);ReflectionTestUtils.setField(debit,"walletLogDao",logs);
        var actualDebit=proxy(debit);
        when(wallets.aggregatePayment(anyLong(),anyInt(),anyString(),anyInt())).thenAnswer(i->actualDebit.aggregatePayment(i.getArgument(0),i.getArgument(1),i.getArgument(2),i.getArgument(3)));
        when(wallets.getOne(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);lockSql(q);long uid=(Long)parameter(q,"uid");locks.add("wallet:"+uid);var w=balances.get(uid);return w==null?null:copy(w,UserWalletBalance::new);});
        when(walletMapper.selectOne(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);lockSql(q);var w=balances.get((Long)parameter(q,"uid"));return w==null?null:copy(w,UserWalletBalance::new);});
        when(walletMapper.update(isNull(),any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(1);long uid=(Long)parameter(q,"uid");var w=balances.get(uid);
            var plan=WalletDebitPlan.calculate(w.getFreePoints(),w.getRechargePoints(),w.getRevenuePoints(),1);
            w.setFreePoints(w.getFreePoints()-plan.free());w.setRechargePoints(w.getRechargePoints()-plan.recharge());w.setRevenuePoints(w.getRevenuePoints()-plan.revenue());return 1;});
        when(wallets.update(any(Wrapper.class))).thenAnswer(i->{if(fail.equals("credit"))return false;Wrapper<?> q=i.getArgument(0);
            var update=(UpdateWrapper<?>)q;assertFalse(update.getSqlSet().contains("points"));balances.get((Long)parameter(q,"uid")).setSecretMoney((BigDecimal)parameter(q,"secret_money"));return true;});
        when(logs.save(any(UserWalletLog.class))).thenAnswer(i->{UserWalletLog l=i.getArgument(0);if((fail.equals("ledger")&&l.getLogType()==2)||(fail.equals("debitLedger")&&l.getLogType()==1))return false;ledger.add(l);return true;});
        when(talks.getById(anyLong())).thenAnswer(i->posts.get(i.getArgument(0,Long.class)));
        when(talks.getOne(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);lockSql(q);long id=(Long)parameter(q,"id");locks.add("talk:"+id);return posts.get(id);});
        when(talks.update(any(Wrapper.class))).thenAnswer(i->{if(fail.equals("counter"))return false;Wrapper<?> q=i.getArgument(0);var post=posts.get((Long)parameter(q,"id"));String set=((UpdateWrapper<?>)q).getSqlSet();
            if(set.contains("share_num"))post.setShareNum((post.getShareNum()==null?0:post.getShareNum())+1);
            else post.setLikeNum(Math.max(0,(post.getLikeNum()==null?0:post.getLikeNum())+(set.contains(" - 1")?-1:1)));return true;});
        when(likes.list(any(Wrapper.class))).thenAnswer(i->{Wrapper<?> q=i.getArgument(0);lockSql(q);long uid=(Long)parameter(q,"uid");long id=(Long)parameter(q,"talk_id");return rows.stream().filter(r->r.getUid()==uid&&r.getTalkId()==id&&r.getType()==1).toList();});
        when(likes.save(any(NearbyTalkLikeShare.class))).thenAnswer(i->{if(fail.equals("like"))return false;rows.add(i.getArgument(0));return true;});
        when(likes.remove(any(Wrapper.class))).thenAnswer(i->{if(fail.equals("remove"))return false;Wrapper<?> q=i.getArgument(0);return rows.removeIf(r->Objects.equals(r.getUid(),parameter(q,"uid"))&&Objects.equals(r.getTalkId(),parameter(q,"talk_id")));});
        when(notices.save(any(NearbyTalkMsg.class))).thenAnswer(i->{if(fail.equals("notice"))return false;messages.add(i.getArgument(0));return true;});
        when(notices.count(any(Wrapper.class))).thenAnswer(i->(long)messages.size());when(notices.remove(any(Wrapper.class))).thenAnswer(i->{if(fail.equals("noticeRemove"))return false;messages.clear();return true;});
        for(long uid:List.of(A,B,C)){var w=new UserWalletBalance();w.setId(uid);w.setUid(uid);w.setFreePoints(0);w.setRechargePoints(uid==A?100:uid==B?38:0);w.setRevenuePoints(0);w.setSecretMoney(BigDecimal.ZERO);balances.put(uid,w);}
        post(271L,B,null);api=proxy(target);
    }
    NearbyTalk post(long id,long author,Long source){var p=new NearbyTalk();p.setId(id);p.setUid(author);p.setForwardId(source);p.setLikeNum(0L);p.setShareNum(0L);posts.put(id,p);return p;}
    int request(long actor,int type) throws Exception {var p=new NearbyTalkLikeShareParam();p.setTalkId(271L);p.setType(type);return api.likeShare(Map.of("x-app-token",Long.toString(actor)),p).getCode();}
    void money(long uid,int coins,String secret){assertEquals(coins,balances.get(uid).getRechargePoints());assertEquals(0,new BigDecimal(secret).compareTo(balances.get(uid).getSecretMoney()));}
    void unchanged(){money(A,100,"0");money(B,38,"0");assertTrue(rows.isEmpty());assertTrue(ledger.isEmpty());assertTrue(messages.isEmpty());assertEquals(0L,posts.get(271L).getLikeNum());}
    @Test void originalLikeUsesOneNamedTransactionAndExactIncomeAndDuplicateIsNotCharged() throws Exception {
        assertEquals(0,request(A,1));money(A,99,"0");money(B,38,"0.05");assertEquals(1,begin);assertEquals(1,commit);
        assertEquals(List.of("wallet:4363","wallet:4364","talk:271"),locks);assertEquals(2,ledger.size());
        assertEquals(-1,ledger.get(0).getCoinAmount());assertEquals(100,ledger.get(0).getBeforeCoinAmount());assertEquals(99,ledger.get(0).getAfterCoinAmount());
        assertEquals(271L,ledger.get(1).getRelatedId());assertEquals(1,messages.size());assertEquals(1L,posts.get(271L).getLikeNum());
        assertNotEquals(0,request(A,1));money(A,99,"0");money(B,38,"0.05");assertEquals(1,rows.size());assertEquals(2,ledger.size());
    }
    @ParameterizedTest @ValueSource(strings={"debitLedger","like","counter","notice","credit","ledger"})
    void everyPostDebitWriteFailureRollsBackActualDebitAndAllResources(String phase){fail=phase;assertThrows(RuntimeException.class,()->request(A,1));unchanged();assertEquals(1,rollback);assertEquals(0,commit);assertEquals(1,begin);}
    @Test void insufficientAndPrivateAndUnknownTypeNeverCreateAnySideEffect() throws Exception {
        assertNotEquals(0,request(C,1));unchanged();posts.get(271L).setOnlyOneself(1);assertNotEquals(0,request(A,1));unchanged();
        posts.get(271L).setOnlyOneself(0);assertNotEquals(0,request(A,0));unchanged();
    }
    @Test void forwardingPaysBothRecipientsAndPayerMayAlsoBeSourceAuthorWithoutRestoringCoins() throws Exception {
        post(270L,A,null);posts.get(271L).setForwardId(270L);
        assertEquals(0,request(A,1));money(A,99,"0.04");money(B,38,"0.01");assertEquals(3,ledger.size());
        assertEquals(List.of("wallet:4363","wallet:4364","talk:270","talk:271"),locks);
        assertEquals(2,ledger.stream().filter(l->l.getLogType()==2).count());
        assertEquals(0,new BigDecimal("0.05").compareTo(ledger.stream().map(UserWalletLog::getSecretMoney).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add)));
    }
    @Test void secondRecipientIncomeFailureRollsBackBothRecipientsAndConsumption(){post(270L,C,null);posts.get(271L).setForwardId(270L);
        doAnswer(i->{UserWalletLog l=i.getArgument(0);if(l.getUid()==C)return false;ledger.add(l);return true;}).when(logs).save(any(UserWalletLog.class));
        assertThrows(RuntimeException.class,()->request(A,1));unchanged();money(C,0,"0");assertEquals(1,rollback);
    }
    @Test void ownLikeAndShareAreFreeAndCancelNeverRefundsPriorPayment() throws Exception {
        assertEquals(0,request(B,1));money(B,38,"0");assertTrue(ledger.isEmpty());assertEquals(0,request(B,3));
        assertEquals(0,request(A,2));money(A,100,"0");assertEquals(1L,posts.get(271L).getShareNum());
        assertEquals(0,request(A,1));assertEquals(0,request(A,3));money(A,99,"0");money(B,38,"0.05");assertEquals(2,ledger.size());assertTrue(messages.isEmpty());
        assertNotEquals(0,request(A,3));assertEquals(0,request(A,1));money(A,98,"0");money(B,38,"0.10");
    }
    @Test void cancellationWriteFailureRestoresLikeCounterAndNotification() throws Exception {
        request(A,1);fail="noticeRemove";assertThrows(RuntimeException.class,()->request(A,3));money(A,99,"0");money(B,38,"0.05");assertEquals(1,rows.size());assertEquals(1,messages.size());assertEquals(1L,posts.get(271L).getLikeNum());assertEquals(1,rollback);
    }
    @Test void freeBucketIsUsedByActualPaymentWithoutMixingSecretCurrency() throws Exception {
        balances.get(A).setFreePoints(1);assertEquals(0,request(A,1));money(A,100,"0");assertEquals(0,balances.get(A).getFreePoints());
        assertEquals(-1,ledger.get(0).getFreeCoinAmount());assertEquals(0,ledger.get(0).getCoinAmount());money(B,38,"0.05");
    }
    @Test void lockedForwardSourceVisibilityOverridesEarlierOrdinaryRead() throws Exception {
        var source=post(270L,C,null);posts.get(271L).setForwardId(270L);
        var nowPrivate=copy(source,NearbyTalk::new);nowPrivate.setOnlyOneself(1);
        doAnswer(i->{Wrapper<?> q=i.getArgument(0);lockSql(q);long id=(Long)parameter(q,"id");return id==270L?nowPrivate:posts.get(id);}).when(talks).getOne(any(Wrapper.class));
        assertNotEquals(0,request(A,1));unchanged();money(C,0,"0");verify(wallets,never()).aggregatePayment(anyLong(),anyInt(),anyString(),anyInt());
    }
    @Test void changedForwardAuthorAfterWalletLocksFailsBeforeAnyPayment() throws Exception {
        var source=post(270L,C,null);posts.get(271L).setForwardId(270L);var changed=copy(source,NearbyTalk::new);changed.setUid(A);
        doAnswer(i->{long id=(Long)parameter(i.getArgument(0),"id");return id==270L?changed:posts.get(id);}).when(talks).getOne(any(Wrapper.class));
        assertThrows(RuntimeException.class,()->request(A,1));unchanged();verify(wallets,never()).aggregatePayment(anyLong(),anyInt(),anyString(),anyInt());
    }
}
