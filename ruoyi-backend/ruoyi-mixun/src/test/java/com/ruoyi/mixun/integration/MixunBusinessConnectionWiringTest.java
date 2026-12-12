package com.ruoyi.mixun.integration;
import javax.sql.DataSource;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.apache.ibatis.session.SqlSessionFactory;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class MixunBusinessConnectionWiringTest {
    @Test void jdbcMapperAndTransactionsUseExplicitBusinessSourceInsteadOfPlatform(){
        DataSource platform=mock(DataSource.class);HikariDataSource business=mock(HikariDataSource.class);when(business.getJdbcUrl()).thenReturn("jdbc:mysql://localhost:3306/mixun_test");
        new ApplicationContextRunner().withUserConfiguration(MixunDatabaseConfiguration.class,MixunModuleConfiguration.class)
            .withBean("platformDataSource",DataSource.class,()->platform).withBean("mixunBusinessDataSource",HikariDataSource.class,()->business,definition->((org.springframework.beans.factory.support.AbstractBeanDefinition)definition).setDefaultCandidate(false))
            .withPropertyValues("mixun.enabled=true","mixun.database.source=existing","mixun.database.schema=mixun_test")
            .run(context->{assertNull(context.getStartupFailure());assertSame(business,context.getBean("mixunJdbcTemplate",JdbcTemplate.class).getDataSource());assertSame(business,context.getBean("mixunTransactionManager",DataSourceTransactionManager.class).getDataSource());assertSame(business,context.getBean("mixunSqlSessionFactory",SqlSessionFactory.class).getConfiguration().getEnvironment().getDataSource());});
        try{verify(platform,never()).getConnection();verify(business,never()).getConnection();}catch(Exception e){throw new AssertionError(e);}
    }
    @Test void unqualifiedPlatformTransactionStillUsesPlatformManagerWhenMixunIsEnabled(){
        DataSource platform=mock(DataSource.class);HikariDataSource business=mock(HikariDataSource.class);when(business.getJdbcUrl()).thenReturn("jdbc:mysql://localhost:3306/mixun_test");CountingManager platformTransactions=new CountingManager();
        new ApplicationContextRunner().withInitializer(context->context.getEnvironment().setActiveProfiles("mixun-wiring-test"))
            .withUserConfiguration(MixunDatabaseConfiguration.class,PlatformTransactionTestConfiguration.class)
            .withBean("platformDataSource",DataSource.class,()->platform).withBean("mixunBusinessDataSource",HikariDataSource.class,()->business,definition->((org.springframework.beans.factory.support.AbstractBeanDefinition)definition).setDefaultCandidate(false))
            .withBean("managedSecretTransactionManager",CountingManager.class,()->platformTransactions)
            .withPropertyValues("mixun.enabled=true","mixun.database.source=existing","mixun.database.schema=mixun_test")
            .run(context->{assertNull(context.getStartupFailure());context.getBean(PlatformTransactionalService.class).execute();assertEquals(1,platformTransactions.begins);assertNotNull(context.getBean("mixunTransactionManager"));});
        try{verify(platform,never()).getConnection();verify(business,never()).getConnection();}catch(Exception e){throw new AssertionError(e);}
    }
    @org.springframework.context.annotation.Configuration(proxyBeanMethods=false)
    @org.springframework.context.annotation.Profile("mixun-wiring-test")
    @org.springframework.transaction.annotation.EnableTransactionManagement
    public static class PlatformTransactionTestConfiguration {
        @org.springframework.context.annotation.Bean PlatformTransactionalService platformTransactionalService(){return new PlatformTransactionalService();}
    }
    public static class PlatformTransactionalService {
        @org.springframework.transaction.annotation.Transactional public void execute(){}
    }
    public static class CountingManager extends org.springframework.transaction.support.AbstractPlatformTransactionManager {
        int begins;
        protected Object doGetTransaction(){return new Object();}
        protected void doBegin(Object transaction,org.springframework.transaction.TransactionDefinition definition){begins++;}
        protected void doCommit(org.springframework.transaction.support.DefaultTransactionStatus status){}
        protected void doRollback(org.springframework.transaction.support.DefaultTransactionStatus status){}
    }
    @Test void enabledModuleWithoutBusinessConnectionFailsBeforeAnyConnectionAttempt(){
        DataSource platform=mock(DataSource.class);
        new ApplicationContextRunner().withUserConfiguration(MixunDatabaseConfiguration.class).withBean("platformDataSource",DataSource.class,()->platform).withPropertyValues("mixun.enabled=true").run(context->assertNotNull(context.getStartupFailure()));
        try{verify(platform,never()).getConnection();}catch(Exception e){throw new AssertionError(e);}
    }
}
