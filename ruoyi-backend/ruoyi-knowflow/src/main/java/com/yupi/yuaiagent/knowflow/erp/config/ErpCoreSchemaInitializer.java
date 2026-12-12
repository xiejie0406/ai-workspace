package com.yupi.yuaiagent.knowflow.erp.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ErpCoreSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    @Value("${erp.core.schema-init:false}")
    private boolean schemaInitEnabled;

    public ErpCoreSchemaInitializer(@Qualifier("erpDataSource") DataSource erpDataSource,
                                    ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public void initSchema() {
        if (!schemaInitEnabled) {
            return;
        }
        if (!schemaInitializationSupport.isDatabaseAvailable("ERP core schema", false)) {
            return;
        }
        try {
            ClassPathResource resource = new ClassPathResource("erp-core-schema.sql");
            String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int successCount = 0;
            for (String statement : sql.split(";")) {
                String normalized = stripLineComments(statement).trim();
                if (!StringUtils.hasText(normalized)
                        || normalized.equalsIgnoreCase("use yu_ai_agent")) {
                    continue;
                }
                try {
                    jdbcTemplate.execute(normalized);
                    successCount++;
                } catch (Exception statementError) {
                    log.debug("ERP core schema statement skipped: {}", statementError.getMessage());
                }
            }
            log.info("ERP core schema initialized, executed {} statements", successCount);
        } catch (Exception e) {
            log.warn("ERP core schema init skipped: {}", e.getMessage());
        }
    }

    private static String stripLineComments(String statement) {
        StringBuilder builder = new StringBuilder();
        for (String line : statement.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString();
    }
}
