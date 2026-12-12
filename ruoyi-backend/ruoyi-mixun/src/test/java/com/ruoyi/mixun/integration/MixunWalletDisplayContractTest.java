package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.model.UserWalletBalance;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Locale;
import javax.sql.DataSource;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 后台钱包只读投影合同；不连接真实数据库、不修改资金或会员数据。 */
class MixunWalletDisplayContractTest {
    private Configuration configuration() throws Exception {
        DataSource source=mock(DataSource.class);
        Configuration config=new MixunModuleConfiguration().mixunSqlSessionFactory(source).getConfiguration();
        verify(source,never()).getConnection();
        return config;
    }
    private UserWalletBalance query() {
        UserWalletBalance query=new UserWalletBalance();
        query.setParams(new HashMap<>());
        return query;
    }
    private String sql(Configuration config,String statement,Object argument) {
        return config.getMappedStatement("com.ruoyi.mixun.mapper.UserWalletBalanceMapper."+statement)
            .getBoundSql(argument).getSql().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);
    }
    @Test void listAndDetailReadProfileLevelByUniqueUidWithLeftJoin() throws Exception {
        Configuration config=configuration();
        for(String statement:new String[]{"selectUserWalletBalanceList","selectUserWalletBalanceById"}) {
            String sql=sql(config,statement,statement.endsWith("List")?query():7L);
            assertTrue(sql.contains("ui.member_level as member_level"));
            assertTrue(sql.contains("from w_user_wallet_balance wb left join w_user_info ui on ui.uid = wb.uid"));
            assertFalse(sql.contains("wb.member_level"));
            assertFalse(sql.contains("coalesce"));
            assertEquals(1,sql.split("left join",-1).length-1);
        }
        assertTrue(sql(config,"selectUserWalletBalanceById",7L).contains("where wb.id = ?"));
    }
    @Test void listFiltersUseSameAuthoritativeLevelAndQualifiedWalletColumns() throws Exception {
        Configuration config=configuration();UserWalletBalance q=query();
        q.setUid(4363L);q.setMemberLevel(0);q.setRechargePoints(100);q.setFreePoints(0);q.setRevenuePoints(0);
        q.getParams().put("beginLastRechargeTime","2026-12-06");q.getParams().put("endLastRechargeTime","2026-12-07");
        String sql=sql(config,"selectUserWalletBalanceList",q);
        assertTrue(sql.contains("wb.uid = ?"));assertTrue(sql.contains("ui.member_level = ?"));
        assertTrue(sql.contains("wb.recharge_points = ?"));assertTrue(sql.contains("wb.free_points = ?"));
        assertTrue(sql.contains("wb.revenue_points = ?"));assertTrue(sql.contains("wb.last_recharge_time between ? and ?"));
        assertFalse(sql(config,"selectUserWalletBalanceList",query()).contains("ui.member_level ="));
    }
    @Test void mappedIntegerPreservesMissingProfileNullVersusGenuineZero() throws Exception {
        Configuration config=configuration();
        var mapping=config.getMappedStatement("com.ruoyi.mixun.mapper.UserWalletBalanceMapper.selectUserWalletBalanceList")
            .getResultMaps().get(0).getResultMappings().stream().filter(m->"memberLevel".equals(m.getProperty())).findFirst().orElseThrow();
        ResultSet row=mock(ResultSet.class);when(row.getInt("member_level")).thenReturn(0);
        when(row.wasNull()).thenReturn(true);assertNull(mapping.getTypeHandler().getResult(row,"member_level"));
        when(row.wasNull()).thenReturn(false);assertEquals(0,mapping.getTypeHandler().getResult(row,"member_level"));
        assertNull(new UserWalletBalance().getMemberLevel());
    }
}
