package com.ruoyi.knowflow;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** 显式开启后才注册业务；数据库、模型和工具不得以启动作为执行入口。 */
@Configuration
@ConditionalOnProperty(prefix="knowflow", name="enabled", havingValue="true")
@ComponentScan(basePackages="com.yupi.yuaiagent", lazyInit=true)
public class KnowFlowModuleConfiguration {
    @Bean(name="knowflowKnowledgeDataSource") @Lazy
    public DataSource knowledgeDataSource(@Value("${knowflow.knowledge.jdbc-url:}") String url,
            @Value("${knowflow.knowledge.username:}") String username,
            @Value("${knowflow.knowledge.password:}") String password) {
        if (url.isBlank()) throw new IllegalStateException("需显式配置原知识库PostgreSQL连接，禁止自动新建数据库");
        if (!url.startsWith("jdbc:postgresql:")) throw new IllegalArgumentException("知识库连接必须是PostgreSQL");
        DriverManagerDataSource source = new DriverManagerDataSource();
        source.setUrl(url); source.setUsername(username); source.setPassword(password);
        return source;
    }
    @Bean(name="knowflowKnowledgeJdbcTemplate") @Lazy
    public JdbcTemplate knowledgeJdbcTemplate(@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeDataSource") DataSource source) {
        return new JdbcTemplate(source);
    }
}
