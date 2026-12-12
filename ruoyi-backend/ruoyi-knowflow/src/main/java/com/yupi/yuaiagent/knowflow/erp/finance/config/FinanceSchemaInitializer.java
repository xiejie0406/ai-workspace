package com.yupi.yuaiagent.knowflow.erp.finance.config;

import com.yupi.yuaiagent.knowflow.erp.config.ErpSchemaInitializationSupport;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * 本地和验收环境可开启的财务助手版本化迁移器。
 * 生产环境默认关闭，由部署流程显式执行迁移脚本。
 */
@Slf4j
@Component
@DependsOn("erpCoreSchemaInitializer")
public class FinanceSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final FinanceProductionProperties properties;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    public FinanceSchemaInitializer(@Qualifier("erpDataSource") DataSource erpDataSource,
                                    FinanceProductionProperties properties,
                                    ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.properties = properties;
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public void initSchema() {
        if (!properties.isSchemaInit()) {
            return;
        }
        if (!schemaInitializationSupport.isDatabaseAvailable("ERP finance assistant schema",
                properties.isSchemaInitFailFast())) {
            return;
        }
        try {
            jdbcTemplate.execute("""
                    create table if not exists erp_fin_schema_history (
                        version varchar(40) primary key,
                        script varchar(255) not null,
                        checksum varchar(64) not null,
                        executed_at datetime not null default current_timestamp
                    ) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务数据库迁移记录'
                    """);
            Resource[] resources = new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:db/migration/erp/finance/V*.sql");
            Arrays.sort(resources, (left, right) -> filename(left).compareTo(filename(right)));
            int migrationCount = 0;
            for (Resource resource : resources) {
                String script = filename(resource);
                String version = script.split("__", 2)[0];
                Integer existing = jdbcTemplate.queryForObject(
                        "select count(*) from erp_fin_schema_history where version=?",
                        Integer.class,
                        version);
                if (existing != null && existing > 0) {
                    continue;
                }
                String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                executeStatements(sql, script);
                jdbcTemplate.update(
                        "insert into erp_fin_schema_history (version, script, checksum) values (?, ?, ?)",
                        version,
                        script,
                        checksum(sql));
                migrationCount++;
            }
            log.info("ERP finance assistant schema migrations finished, applied {} migrations", migrationCount);
        } catch (Exception e) {
            if (properties.isSchemaInitFailFast()) {
                throw new IllegalStateException("ERP finance assistant schema init failed", e);
            }
            log.warn("ERP finance assistant schema init skipped: {}", e.getMessage());
        }
    }

    private void executeStatements(String sql, String script) {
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
                if (properties.isSchemaInitFailFast()) {
                    throw statementError;
                }
                log.debug("ERP finance migration statement skipped in {}: {}", script, statementError.getMessage());
            }
        }
        log.info("ERP finance migration {} executed {} statements", script, successCount);
    }

    private String filename(Resource resource) {
        return resource.getFilename() == null ? "" : resource.getFilename();
    }

    private String checksum(String sql) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(sql.getBytes(StandardCharsets.UTF_8)));
    }
}
