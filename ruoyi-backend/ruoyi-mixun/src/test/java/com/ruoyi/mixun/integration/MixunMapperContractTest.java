package com.ruoyi.mixun.integration;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
/** 仅解析映射并检查BaseMapper注入，不向真实数据库发起连接。 */
class MixunMapperContractTest {
    @Test void allMapperXmlLoadsInIsolatedFactory() throws Exception {
        DataSource source=mock(DataSource.class);
        var factory=new MixunModuleConfiguration().mixunSqlSessionFactory(source);
        assertTrue(factory.getConfiguration().hasStatement("com.ruoyi.mixun.mapper.UserWalletBalanceMapper.selectById"));
        assertTrue(factory.getConfiguration().hasStatement("com.ruoyi.mixun.mapper.UserWalletBalanceMapper.selectUserWalletBalanceList"));
        verify(source,never()).getConnection();
    }
}
