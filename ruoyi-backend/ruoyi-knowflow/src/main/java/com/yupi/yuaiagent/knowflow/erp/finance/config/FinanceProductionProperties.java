package com.yupi.yuaiagent.knowflow.erp.finance.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Finance assistant runtime switches. Production keeps schema and demo data
 * disabled; local development can opt in through application-local.yml/env vars.
 */
@Component
@ConfigurationProperties(prefix = "erp.finance")
public class FinanceProductionProperties {

    private boolean schemaInit = false;
    private boolean schemaInitFailFast = false;
    private boolean seedDataEnabled = false;
    private boolean requireUserContext = true;
    private boolean devUserFallbackEnabled = false;

    public boolean isSchemaInit() {
        return schemaInit;
    }

    public void setSchemaInit(boolean schemaInit) {
        this.schemaInit = schemaInit;
    }

    public boolean isSchemaInitFailFast() {
        return schemaInitFailFast;
    }

    public void setSchemaInitFailFast(boolean schemaInitFailFast) {
        this.schemaInitFailFast = schemaInitFailFast;
    }

    public boolean isSeedDataEnabled() {
        return seedDataEnabled;
    }

    public void setSeedDataEnabled(boolean seedDataEnabled) {
        this.seedDataEnabled = seedDataEnabled;
    }

    public boolean isRequireUserContext() {
        return requireUserContext;
    }

    public void setRequireUserContext(boolean requireUserContext) {
        this.requireUserContext = requireUserContext;
    }

    public boolean isDevUserFallbackEnabled() {
        return devUserFallbackEnabled;
    }

    public void setDevUserFallbackEnabled(boolean devUserFallbackEnabled) {
        this.devUserFallbackEnabled = devUserFallbackEnabled;
    }
}
