package com.ruoyi.mixun.integration;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.UserWalletLogDao;
import com.ruoyi.mixun.service.business.impl.UserWalletBalanceServiceImpl;
import com.ruoyi.mixun.common.constant.FundSource;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
class WalletCreditLedgerTest {
    @Test void creditedBucketsMatchRecordedDeltas(){
        var assistant=new MapperBuilderAssistant(new MybatisConfiguration(),"wallet-credit-test");assistant.setCurrentNamespace(UserWalletBalanceMapper.class.getName());TableInfoHelper.initTableInfo(assistant,UserWalletBalance.class);
        var mapper=mock(UserWalletBalanceMapper.class);var logs=mock(UserWalletLogDao.class);var service=new UserWalletBalanceServiceImpl();ReflectionTestUtils.setField(service,"baseMapper",mapper);ReflectionTestUtils.setField(service,"userWalletBalanceMapper",mapper);ReflectionTestUtils.setField(service,"walletLogDao",logs);
        var before=new UserWalletBalance();before.setUid(1L);before.setRechargePoints(20);before.setFreePoints(3);before.setRevenuePoints(7);when(mapper.selectOne(any(Wrapper.class))).thenReturn(before);when(mapper.update(isNull(),any(Wrapper.class))).thenReturn(1);when(logs.save(any(UserWalletLog.class))).thenReturn(true);
        assertTrue(service.doCreditWithLog(1L,10,2,0,5L,FundSource.RECHARGE,"模拟充值"));var capture=ArgumentCaptor.forClass(UserWalletLog.class);verify(logs).save(capture.capture());var ledger=capture.getValue();assertEquals(10,ledger.getCoinAmount());assertEquals(2,ledger.getFreeCoinAmount());assertEquals(ledger.getBeforeCoinAmount()+ledger.getCoinAmount(),ledger.getAfterCoinAmount());assertEquals(ledger.getBeforeFreeCoinAmount()+ledger.getFreeCoinAmount(),ledger.getAfterFreeCoinAmount());assertEquals(2,ledger.getLogType());
    }
}
