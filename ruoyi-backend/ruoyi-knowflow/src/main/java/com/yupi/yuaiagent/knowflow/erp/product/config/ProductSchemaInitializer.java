package com.yupi.yuaiagent.knowflow.erp.product.config;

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

/**
 * 本地开发阶段自动补齐商品助手表结构（含 AI 嵌入扩展字段）。
 * SQL 使用 if not exists，不会删除或覆盖已有业务数据。
 */
@Slf4j
@Component
@DependsOn("erpCoreSchemaInitializer")
public class ProductSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    @Value("${erp.product.schema-init:false}")
    private boolean schemaInitEnabled;

    public ProductSchemaInitializer(@Qualifier("erpDataSource") DataSource erpDataSource,
                                    ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public void initSchema() {
        if (!schemaInitEnabled) {
            return;
        }
        if (!schemaInitializationSupport.isDatabaseAvailable("ERP product assistant schema", false)) {
            return;
        }
        try {
            ClassPathResource resource = new ClassPathResource("erp-product-assistant-schema.sql");
            String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int successCount = 0;
            for (String statement : sql.split(";")) {
                String normalized = statement.trim();
                if (!StringUtils.hasText(normalized)
                        || normalized.startsWith("--")
                        || normalized.equalsIgnoreCase("use yu_ai_agent")) {
                    continue;
                }
                try {
                    jdbcTemplate.execute(normalized);
                    successCount++;
                } catch (Exception statementError) {
                    log.debug("ERP product schema statement skipped: {}", statementError.getMessage());
                }
            }
            log.info("ERP product assistant schema initialized, executed {} statements", successCount);
        } catch (Exception e) {
            log.warn("ERP product assistant schema init skipped: {}", e.getMessage());
        }
    }
}
