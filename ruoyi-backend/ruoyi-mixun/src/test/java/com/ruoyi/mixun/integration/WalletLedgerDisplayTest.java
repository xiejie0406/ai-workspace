package com.ruoyi.mixun.integration;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.model.UserWalletLog;
import com.ruoyi.mixun.service.business.UserWalletLogDao;
import com.ruoyi.mixun.service.business.impl.UserWalletBalanceServiceImpl;
import com.ruoyi.mixun.vo.business.ConsumeListRequest;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WalletLedgerDisplayTest {
    private UserWalletLogDao logs;
    private UserWalletBalanceServiceImpl service;

    @BeforeEach void setup() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "ledger-display-test");
        assistant.setCurrentNamespace("ledger-display");
        TableInfoHelper.initTableInfo(assistant, UserWalletLog.class);
        logs = mock(UserWalletLogDao.class);
        service = new UserWalletBalanceServiceImpl();
        ReflectionTestUtils.setField(service, "walletLogDao", logs);
    }

    private String display(Integer coin, Integer free, Integer revenue, String secret, Integer type) {
        var ledger = new UserWalletLog();
        ledger.setCoinAmount(coin); ledger.setFreeCoinAmount(free); ledger.setRevenueCoinAmount(revenue);
        ledger.setSecretMoney(secret == null ? null : new BigDecimal(secret)); ledger.setLogType(type);
        when(logs.page(any(Page.class), any(Wrapper.class))).thenAnswer(invocation -> {
            Page<UserWalletLog> page = invocation.getArgument(0);
            assertEquals(2, page.getCurrent()); assertEquals(7, page.getSize());
            Wrapper<UserWalletLog> query = invocation.getArgument(1);
            assertTrue(query.getSqlSegment().contains("uid ="));
            assertTrue(query.getSqlSegment().contains("create_at DESC"));
            assertTrue(((com.baomidou.mybatisplus.core.conditions.AbstractWrapper<?, ?, ?>) query)
                    .getParamNameValuePairs().containsValue(4363L));
            page.setRecords(List.of(ledger)); return page;
        });
        var request = new ConsumeListRequest(); request.setPage(2); request.setSize(7); request.setLogType(type);
        return service.listConsumeDetailsByType(4363L, request).getConsumeInfos().get(0).getConsumeAmount();
    }

    @Test void rechargeIncomeShowsActualCoinDelta() { assertEquals("100密币", display(100, 0, 0, "0.00", 2)); }
    @Test void secretIncomeKeepsItsOwnUnitAndScale() { assertEquals("12.50密宝", display(0, null, 0, "12.50", 2)); }
    @Test void mixedBucketsAreSeparateAndSigned() {
        assertEquals("-10密币、-2赠送密币、-3收益积分、-1.25密宝", display(-10, -2, -3, "-1.25", 1));
    }
    @Test void nullAndZeroDoNotInventCurrency() {
        assertEquals("0", display(null, null, null, null, null));
        assertEquals("0", display(0, 0, 0, "0.00", 2));
    }
    @Test void withdrawalFilterStillUsesIncomeAndDetailFour() {
        assertEquals("-8.00密宝", display(null, null, null, "-8.00", 3));
        var capture = org.mockito.ArgumentCaptor.forClass(Wrapper.class);
        verify(logs).page(any(Page.class), capture.capture());
        var query = (com.baomidou.mybatisplus.core.conditions.AbstractWrapper<?, ?, ?>) capture.getValue();
        assertTrue(query.getSqlSegment().contains("log_type ="));
        assertTrue(query.getSqlSegment().contains("detail_type ="));
        assertTrue(query.getParamNameValuePairs().containsValue(2));
        assertTrue(query.getParamNameValuePairs().containsValue(4));
        assertFalse(query.getParamNameValuePairs().containsValue(3));
    }
}
