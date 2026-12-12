package com.yupi.yuaiagent.knowflow.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class KnowFlowSchemaInitializer {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    @Value("${knowflow.schema-init:false}")
    private boolean schemaInitEnabled;

    public KnowFlowSchemaInitializer(@Qualifier("knowflowKnowledgeDataSource") DataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    public void initSchema() {
        if (!schemaInitEnabled) {
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource("knowflow-schema.sql"));
            populator.setContinueOnError(false);
            populator.execute(dataSource);

            Integer knowledgeBaseCount = jdbcTemplate.queryForObject(
                    "select count(*) from kf_knowledge_base where deleted = false",
                    Integer.class
            );
            log.info("KnowFlow schema initialized, knowledge base count: {}",
                    knowledgeBaseCount == null ? 0 : knowledgeBaseCount);
        } catch (Exception e) {
            log.warn("KnowFlow schema init skipped: {}", e.getMessage());
        }
    }
}
