package com.yupi.yuaiagent.knowflow.erp.warehouse.config;

import com.yupi.yuaiagent.knowflow.erp.warehouse.service.WarehouseProductionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.background", name="enabled", havingValue="true")
@Component
public class WarehouseAnomalyScanScheduler {

    private final WarehouseProductionService warehouseProductionService;

    @Value("${erp.warehouse.anomaly-scan-enabled:true}")
    private boolean enabled;

    public WarehouseAnomalyScanScheduler(WarehouseProductionService warehouseProductionService) {
        this.warehouseProductionService = warehouseProductionService;
    }

    @Scheduled(
            fixedDelayString = "${erp.warehouse.anomaly-scan-delay-ms:3600000}",
            initialDelayString = "${erp.warehouse.anomaly-scan-initial-delay-ms:180000}"
    )
    public void scan() {
        if (!enabled) {
            return;
        }
        try {
            warehouseProductionService.runAnomalyScan(Map.of(
                    "triggerType", "scheduled",
                    "operatorName", "system scheduler"
            ));
        } catch (Exception e) {
            log.debug("Warehouse anomaly scheduled scan skipped: {}", e.getMessage());
        }
    }
}
