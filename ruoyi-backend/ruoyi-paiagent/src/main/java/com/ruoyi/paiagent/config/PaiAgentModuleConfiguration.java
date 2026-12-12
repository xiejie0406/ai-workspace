package com.ruoyi.paiagent.config;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** 沿用平台已有数据源，隔离 MyBatis-Plus 映射；没有建库、种子数据或启动模型调用。 */
@Configuration("paiagentPaiAgentModuleConfiguration")
@ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
@org.springframework.boot.context.properties.EnableConfigurationProperties(PaiAgentMcpProperties.class)
@MapperScan(basePackages="com.ruoyi.paiagent.mapper", sqlSessionFactoryRef="paiagentSqlSessionFactory", nameGenerator=org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class)
public class PaiAgentModuleConfiguration {
    @Bean
    public SqlSessionFactory paiagentSqlSessionFactory(@Qualifier("dynamicDataSource") DataSource dataSource,
                                                       MyMetaObjectHandler handler) throws Exception {
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setCacheEnabled(false);
        factory.setConfiguration(configuration);
        GlobalConfig global = new GlobalConfig();
        global.setMetaObjectHandler(handler);
        GlobalConfig.DbConfig db = new GlobalConfig.DbConfig();
        db.setLogicDeleteField("deleted");db.setLogicDeleteValue("1");db.setLogicNotDeleteValue("0");
        global.setDbConfig(db);factory.setGlobalConfig(global);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/paiagent/**/*.xml"));
        return factory.getObject();
    }
    @Bean(name="paiagentExecutionPool", destroyMethod="shutdown")
    public ThreadPoolTaskExecutor paiagentExecutionPool(
        @org.springframework.beans.factory.annotation.Value("${paiagent.execution.threads:4}") int threads,
        @org.springframework.beans.factory.annotation.Value("${paiagent.execution.queue-capacity:32}") int capacity) {
        ThreadPoolTaskExecutor pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(threads);pool.setMaxPoolSize(threads);pool.setQueueCapacity(capacity);
        pool.setThreadNamePrefix("paiagent-");pool.initialize();return pool;
    }
}
