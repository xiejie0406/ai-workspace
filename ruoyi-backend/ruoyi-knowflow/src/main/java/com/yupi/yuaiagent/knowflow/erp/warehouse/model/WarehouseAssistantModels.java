package com.yupi.yuaiagent.knowflow.erp.warehouse.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class WarehouseAssistantModels {

    private WarehouseAssistantModels() {
    }

    public record DashboardMetric(
            String key,
            String label,
            String value,
            String unit,
            String trend,
            String level
    ) {
    }

    public record WarehouseDashboard(
            List<DashboardMetric> metrics,
            List<InventoryAnomaly> criticalAnomalies,
            List<ReplenishmentSuggestion> replenishmentSuggestions,
            List<TaskDraft> taskDrafts,
            List<WarehouseOption> warehouses
    ) {
    }

    public record WarehouseOption(
            String warehouseCode,
            String warehouseName,
            String region
    ) {
    }

    public record InventoryRecord(
            Long id,
            String itemCode,
            String itemName,
            String spec,
            String category,
            String warehouseCode,
            String warehouseName,
            String locationCode,
            String lotNo,
            String status,
            BigDecimal onHandQty,
            BigDecimal availableQty,
            BigDecimal reservedQty,
            BigDecimal frozenQty,
            Integer shelfLifeDays,
            Integer stockAgeDays,
            String lastTransactionAt,
            BigDecimal unitCost,
            String sourceDocument
    ) {
    }

    public record InventoryListResult(
            List<InventoryRecord> records,
            Integer total,
            Integer pageNo,
            Integer pageSize
    ) {
    }

    public record InventoryAnomaly(
            String anomalyNo,
            String type,
            String title,
            String severity,
            String itemCode,
            String itemName,
            String warehouseName,
            String locationCode,
            String impact,
            String explanation,
            String suggestedAction,
            String status,
            List<SourceRef> sources
    ) {
    }

    public record ReplenishmentSuggestion(
            String suggestionNo,
            String itemCode,
            String itemName,
            String warehouseName,
            BigDecimal availableQty,
            BigDecimal safetyStock,
            BigDecimal suggestedQty,
            String reason,
            String priority,
            String action
    ) {
    }

    public record SourceRef(
            String type,
            String title,
            String refNo,
            String detail
    ) {
    }

    public record AiActionResponse(
            String type,
            String title,
            String severity,
            String message,
            String action,
            Map<String, Object> payload,
            List<SourceRef> sources
    ) {
    }

    public record TaskDraft(
            Long id,
            String draftNo,
            String taskType,
            String title,
            String priority,
            String status,
            String target,
            String suggestion,
            String createdAt,
            Map<String, Object> payload
    ) {
    }

    public record AvailabilityCheck(
            String orderNo,
            String result,
            String summary,
            List<InventoryRecord> matchedInventory,
            List<ReplenishmentSuggestion> shortages,
            List<SourceRef> sources
    ) {
    }

    public record PutawayRecommendation(
            String inboundNo,
            String itemCode,
            String itemName,
            String recommendedLocation,
            String reason,
            List<String> checks,
            TaskDraft taskDraft
    ) {
    }

    public record PickingRecommendation(
            String outboundNo,
            String itemCode,
            String itemName,
            BigDecimal requiredQty,
            List<PickLine> pickLines,
            String reason,
            TaskDraft taskDraft
    ) {
    }

    public record PickLine(
            String warehouseName,
            String locationCode,
            String lotNo,
            BigDecimal pickQty,
            String rule
    ) {
    }

    public record WarehouseTask(
            Long id,
            String taskNo,
            String sourceDraftNo,
            String taskType,
            String title,
            String priority,
            String status,
            String target,
            String suggestion,
            String assigneeName,
            String confirmedBy,
            String confirmedAt,
            String startedAt,
            String completedAt,
            String cancelledReason,
            String createdAt,
            Map<String, Object> payload
    ) {
    }

    public record WarehouseTaskLine(
            Long id,
            String taskNo,
            String lineNo,
            String itemCode,
            String itemName,
            String warehouseCode,
            String warehouseName,
            String locationCode,
            String lotNo,
            BigDecimal planQty,
            BigDecimal actualQty,
            String lineStatus,
            String remark
    ) {
    }

    public record WarehouseTaskDetail(
            WarehouseTask task,
            List<WarehouseTaskLine> lines,
            List<AuditLogRecord> audits
    ) {
    }

    public record InventoryTransaction(
            Long id,
            String transactionNo,
            String transactionType,
            String itemCode,
            String itemName,
            String warehouseCode,
            String warehouseName,
            String locationCode,
            String lotNo,
            BigDecimal changeQty,
            BigDecimal beforeQty,
            BigDecimal afterQty,
            String sourceBizType,
            String sourceBizNo,
            String remark,
            String transactionAt
    ) {
    }

    public record InventoryTransactionResult(
            List<InventoryTransaction> records,
            Integer total,
            Integer pageNo,
            Integer pageSize
    ) {
    }

    public record AuditLogRecord(
            String auditNo,
            String bizType,
            String bizNo,
            String action,
            String beforeStatus,
            String afterStatus,
            String operatorName,
            String remark,
            String createdAt
    ) {
    }
}
