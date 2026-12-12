package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.service.business.IRechargeOrderService;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.service.business.TaskDetailDao;
import com.ruoyi.mixun.service.business.IUserinfoService;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class MockPaymentServiceTest {
    private final IRechargeOrderService orders=mock(IRechargeOrderService.class);
    private final IUserWalletBalanceService wallets=mock(IUserWalletBalanceService.class);
    private final TaskDetailDao tasks=mock(TaskDetailDao.class);
    private final IUserinfoService users=mock(IUserinfoService.class);
    private final RechargeSuccessEffects effects=mock(RechargeSuccessEffects.class);
    private final MockPaymentService service=new MockPaymentService(orders,wallets,tasks,users,effects);
    private RechargeOrder order(long uid,int status,int channel){RechargeOrder order=new RechargeOrder();order.setId(5L);order.setRechargeId("TEST-ORDER");order.setUid(uid);order.setRechargeStatus(status);order.setRechargeChannel(channel);order.setCoinAmount(10);order.setCashbackCoinAmount(2);order.setProductType(1);return order;}
    @Test void cannotConfirmOtherUsersOrder(){when(orders.getOne(any(Wrapper.class))).thenReturn(order(2,0,99));assertThrows(IllegalArgumentException.class,()->service.confirm(1L,"TEST-ORDER"));verifyNoInteractions(wallets);}
    @Test void cannotTreatRealChannelAsMock(){when(orders.getOne(any(Wrapper.class))).thenReturn(order(1,0,1));assertThrows(IllegalArgumentException.class,()->service.confirm(1L,"TEST-ORDER"));verifyNoInteractions(wallets);}
    @Test void repeatedConfirmationDoesNotCreditAgain(){when(orders.getOne(any(Wrapper.class))).thenReturn(order(1,1,99));assertEquals("PAID",service.confirm(1L,"TEST-ORDER").get("paymentStatus"));verifyNoInteractions(wallets);}
    @Test void cancelledOrderCannotBeConfirmed(){when(orders.getOne(any(Wrapper.class))).thenReturn(order(1,2,99));assertThrows(IllegalStateException.class,()->service.confirm(1L,"TEST-ORDER"));verifyNoInteractions(wallets);}
    @Test void failedLedgerCreditDoesNotMarkOrderPaid(){when(orders.getOne(any(Wrapper.class))).thenReturn(order(1,0,99));when(wallets.doCreditWithLog(any(),any(),any(),any(),any(),any(),any())).thenReturn(false);assertThrows(IllegalStateException.class,()->service.confirm(1L,"TEST-ORDER"));verify(orders,never()).update(any(Wrapper.class));}
    @Test void successfulConfirmationCreditsSnapshotAndAppliesExistingMemberRule(){
        RechargeOrder order=order(1,0,99);order.setRechargeAmount(500);when(orders.getOne(any(Wrapper.class))).thenReturn(order);
        when(wallets.doCreditWithLog(eq(1L),eq(10),eq(2),eq(0),eq(5L),any(),any())).thenReturn(true);when(orders.update(any(Wrapper.class))).thenReturn(true);when(orders.getRechargeAmountByUid(1L,5L)).thenReturn(1000L);
        var task=new com.ruoyi.mixun.model.TaskDetail();task.setLevel(3);when(tasks.getEnrollReach(1500,1)).thenReturn(task);when(users.updateMemberLevel(1L,3)).thenReturn(true);
        assertEquals("PAID",service.confirm(1L,"TEST-ORDER").get("paymentStatus"));verify(users).updateMemberLevel(1L,3);verify(effects).apply(order,true);
    }
}
