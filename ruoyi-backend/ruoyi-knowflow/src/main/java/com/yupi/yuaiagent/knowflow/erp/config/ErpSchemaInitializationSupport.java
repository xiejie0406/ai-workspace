package com.yupi.yuaiagent.knowflow.erp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Slf4j
@Component
public class ErpSchemaInitializationSupport {

    private final DataSource erpDataSource;
    private final Object availabilityMonitor = new Object();

    private volatile Boolean databaseAvailable;
    private volatile String databaseUnavailableMessage;

    public ErpSchemaInitializationSupport(@Qualifier("erpDataSource") DataSource erpDataSource) {
        this.erpDataSource = erpDataSource;
    }

    public boolean isDatabaseAvailable(String initializerName, boolean failFast) {
        Boolean cachedResult = databaseAvailable;
        if (cachedResult != null) {
            if (!cachedResult && failFast) {
                throw new IllegalStateException(unavailableMessage(initializerName));
            }
            return cachedResult;
        }

        synchronized (availabilityMonitor) {
            cachedResult = databaseAvailable;
            if (cachedResult != null) {
                if (!cachedResult && failFast) {
                    throw new IllegalStateException(unavailableMessage(initializerName));
                }
                return cachedResult;
            }
            databaseAvailable = checkDatabaseAvailable(initializerName, failFast);
            return databaseAvailable;
        }
    }

    private boolean checkDatabaseAvailable(String initializerName, boolean failFast) {
        try (Connection connection = erpDataSource.getConnection()) {
            if (!connection.isValid(1)) {
                throw new IllegalStateException("connection validation returned false");
            }
            return true;
        } catch (Exception e) {
            databaseUnavailableMessage = rootMessage(e);
            if (failFast) {
                throw new IllegalStateException(unavailableMessage(initializerName), e);
            }
            log.warn("ERP schema initialization skipped because datasource is unavailable (first requested by {}): {}",
                    initializerName, databaseUnavailableMessage);
            return false;
        }
    }

    private String unavailableMessage(String initializerName) {
        String message = databaseUnavailableMessage == null ? "unknown reason" : databaseUnavailableMessage;
        return "ERP datasource unavailable for " + initializerName + ": " + message;
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        if (message == null || message.isBlank()) {
            return current.getClass().getSimpleName();
        }
        return message;
    }
}
