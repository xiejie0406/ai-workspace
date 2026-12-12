package com.ruoyi.paiagent.service;

import com.ruoyi.system.secret.ManagedSecretTransactionConfiguration;
import com.ruoyi.paiagent.mapper.LLMGlobalConfigMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 真实事务代理下存在多个管理器，不能依靠单库默认选择或仅检查注解字符串。 */
class PaiAgentTransactionSelectionTest {
    @Test
    void platformDataSourceIsReusedByPaiAgentTransactionManager() {
        DataSource dataSource = mock(DataSource.class);
        var manager = (org.springframework.jdbc.datasource.DataSourceTransactionManager)
                new ManagedSecretTransactionConfiguration().managedSecretTransactionManager(dataSource);
        assertSame(dataSource, manager.getDataSource());
        verifyNoInteractions(dataSource);
    }

    @Test
    void proxiedBusinessMethodSelectsSharedMySqlManagerAmongMultipleCandidates() {
        try (var context = new AnnotationConfigApplicationContext(TransactionFixture.class)) {
            LLMGlobalConfigService service = context.getBean(LLMGlobalConfigService.class);
            assertTrue(AopUtils.isAopProxy(service));
            // 不存在的模型删除会正常返回，但仍必须先进入业务事务。
            service.deleteConfig(17L);
            PlatformTransactionManager selected = context.getBean("managedSecretTransactionManager", PlatformTransactionManager.class);
            PlatformTransactionManager other = context.getBean("otherTransactionManager", PlatformTransactionManager.class);
            verify(selected).getTransaction(any(TransactionDefinition.class));
            verify(selected).commit(any(TransactionStatus.class));
            verifyNoInteractions(other);
        }
    }

    @EnableTransactionManagement(proxyTargetClass = true)
    static class TransactionFixture {
        @Bean
        LLMGlobalConfigService service() {
            LLMGlobalConfigService service = spy(new LLMGlobalConfigService());
            doReturn(null).when(service).getMetadataById(17L);
            return service;
        }

        @Bean
        ManagedSecretService managedSecrets() { return mock(ManagedSecretService.class); }

        @Bean
        PaiAgentSecretResolver secretResolver(ManagedSecretService secrets) { return new PaiAgentSecretResolver(secrets); }

        @Bean
        LLMGlobalConfigMapper mapper() { return mock(LLMGlobalConfigMapper.class); }

        @Bean("managedSecretTransactionManager")
        PlatformTransactionManager selectedManager() {
            PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
            when(manager.getTransaction(any(TransactionDefinition.class))).thenReturn(new SimpleTransactionStatus());
            return manager;
        }

        @Bean("otherTransactionManager")
        PlatformTransactionManager otherManager() { return mock(PlatformTransactionManager.class); }
    }
}
