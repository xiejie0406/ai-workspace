package com.yupi.yuaiagent.knowflow.erp.planning.config;

import com.yupi.yuaiagent.knowflow.erp.config.ErpSchemaInitializationSupport;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@DependsOn("erpCoreSchemaInitializer")
public class PlanningSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    @Value("${erp.planning.schema-init:false}")
    private boolean schemaInitEnabled;

    public PlanningSchemaInitializer(@Qualifier("erpDataSource") DataSource erpDataSource,
                                     ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public void initSchema() {
        if (!schemaInitEnabled) {
            return;
        }
        if (!schemaInitializationSupport.isDatabaseAvailable("ERP planning schema", false)) {
            return;
        }
        try {
            ClassPathResource resource = new ClassPathResource("erp-planning-schema.sql");
            String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            StringBuilder executableSql = new StringBuilder();
            for (String line : sql.split("\\R")) {
                String normalizedLine = line.trim();
                if (normalizedLine.startsWith("--")) {
                    continue;
                }
                executableSql.append(line).append('\n');
            }
            int successCount = 0;
            for (String statement : executableSql.toString().split(";")) {
                String normalized = statement.trim();
                if (!StringUtils.hasText(normalized)
                        || normalized.equalsIgnoreCase("use yu_ai_agent")) {
                    continue;
                }
                try {
                    jdbcTemplate.execute(normalized);
                    successCount++;
                } catch (Exception statementError) {
                    log.debug("ERP planning schema statement skipped: {}", statementError.getMessage());
                }
            }
            log.info("ERP planning schema initialized, executed {} statements", successCount);
        } catch (Exception e) {
            log.warn("ERP planning schema init skipped: {}", e.getMessage());
        }
    }
}
