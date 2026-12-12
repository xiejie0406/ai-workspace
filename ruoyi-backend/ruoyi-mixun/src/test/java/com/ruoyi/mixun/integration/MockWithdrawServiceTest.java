package com.ruoyi.mixun.integration;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
class MockWithdrawServiceTest {
    final ISettleWithdrawAuditService audits=mock(ISettleWithdrawAuditService.class);final IUserWalletBalanceService wallets=mock(IUserWalletBalanceService.class);final UserWalletLogDao logs=mock(UserWalletLogDao.class);final MockWithdrawService service=new MockWithdrawService(audits,wallets,logs);
    SettleWithdrawAudit audit(int status){var a=new SettleWithdrawAudit();a.setId(3L);a.setUid(1L);a.setWithdrawStatus(status);a.setCrystalAmount(BigDecimal.TEN);a.setRmbAmount(BigDecimal.TEN);return a;}
    @Test void otherUsersCannotCancel(){when(audits.getOne(any(Wrapper.class))).thenReturn(audit(0));assertThrows(IllegalArgumentException.class,()->service.cancel(2L,3L));verifyNoInteractions(wallets,logs);}
    @Test void repeatedCancelDoesNotCreditTwice(){when(audits.getOne(any(Wrapper.class))).thenReturn(audit(5));service.cancel(1L,3L);verifyNoInteractions(wallets,logs);}
    @Test void cancelledRequestCannotBeApproved(){when(audits.getOne(any(Wrapper.class))).thenReturn(audit(5));assertThrows(IllegalStateException.class,()->service.approve(3L));verify(audits,never()).update(any(Wrapper.class));}
    @Test void onlyPositiveWholeWithdrawalAmountsAllowed(){for(String value:new String[]{"0","-1","0.01"})assertThrows(IllegalArgumentException.class,()->MockWithdrawService.validateAmount(new BigDecimal(value)));assertDoesNotThrow(()->MockWithdrawService.validateAmount(new BigDecimal("10.00")));}
    @Test void refundCreatesPositiveIncomeLedgerInsteadOfDeletingOriginal(){when(audits.getOne(any(Wrapper.class))).thenReturn(audit(0));var wallet=new UserWalletBalance();wallet.setUid(1L);wallet.setSecretMoney(new BigDecimal("20"));when(wallets.getOne(any(Wrapper.class))).thenReturn(wallet);when(audits.update(any(Wrapper.class))).thenReturn(true);when(wallets.update(any(Wrapper.class))).thenReturn(true);when(logs.save(any(UserWalletLog.class))).thenReturn(true);service.cancel(1L,3L);var capture=ArgumentCaptor.forClass(UserWalletLog.class);verify(logs).save(capture.capture());assertEquals(2,capture.getValue().getLogType());assertEquals(BigDecimal.TEN,capture.getValue().getSecretMoney());assertEquals(3L,capture.getValue().getRelatedId());}
}
