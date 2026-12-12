package com.yupi.yuaiagent.knowflow.erp.planning.model;

import java.util.List;
import java.util.Map;

public class PlanningModels {

    public record SummaryCard(String label, String value, String hint) {
    }

    public record Bom(
            String id,
            String productCode,
            String productName,
            String version,
            int materialCount,
            String keyMaterials,
            String lossRate,
            String status,
            String risk,
            List<BomItem> items) {
    }

    public record BomItem(
            String materialCode,
            String materialName,
            String unit,
            double qtyPer,
            double lossRate,
            double availableQty,
            double requiredQty,
            String status) {
    }

    public record Routing(
            String id,
            String productCode,
            String productName,
            String version,
            String status,
            String totalHours,
            List<OperationStep> operations) {
    }

    public record OperationStep(
            String no,
            String name,
            String workCenter,
            String equipment,
            String hours,
            String changeover,
            String quality) {
    }

    public record ResourceLine(
            String id,
            String workshop,
            String name,
            String status,
            int equipmentCount,
            String load,
            String shift,
            String note) {
    }

    public record CalendarLine(
            String id,
            String name,
            String status,
            String load,
            String impact,
            List<CalendarSlot> slots) {
    }

    public record CalendarSlot(String day, String text, String time, String type) {
    }

    public record ManufacturingOverview(
            List<SummaryCard> summaryCards,
            List<Bom> boms,
            List<Routing> routings,
            List<ResourceLine> resources,
            List<CalendarLine> calendars) {
    }

    public record OrderPoolItem(
            String id,
            String orderNo,
            String customer,
            String productCode,
            String productName,
            String qty,
            String dueDate,
            String priority,
            String workshop,
            String productStatus,
            String bomStatus,
            String routingStatus,
            String inventoryStatus,
            String readiness,
            String risk,
            List<String> risks,
            List<ReadinessIssue> issues) {
    }

    public record ReadinessIssue(
            String key,
            String title,
            String level,
            String detail,
            String actionText,
            String route,
            Map<String, String> query) {
    }

    public record PlanningOrderQuery(
            String keyword,
            String workshop,
            String priority,
            String readiness) {
    }

    public record PlanningRequest(
            List<String> orderIds,
            String workshop,
            String dateFrom,
            String dateTo,
            String goal,
            List<String> adjustments) {
    }

    public record TaskMoveRequest(
            String resourceCode,
            String resourceName,
            String startTime,
            String endTime,
            String operatorName,
            String reason) {
    }

    public record ReadinessItem(String name, String detail, String status, String level) {
    }

    public record MaterialReadinessItem(
            String orderNo,
            String productCode,
            String materialCode,
            String materialName,
            String unit,
            double requiredQty,
            double availableQty,
            double lockedQty,
            double onOrderQty,
            double shortageQty,
            String expectedDate,
            String substituteMaterial,
            String status,
            String suggestion) {
    }

    public record RiskItem(String key, String title, String level, String text, String suggestion) {
    }

    public record ReadinessResult(
            String status,
            String text,
            int selectedCount,
            int readyCount,
            int warningCount,
            int blockedCount,
            List<ReadinessItem> checks,
            List<RiskItem> risks,
            List<MaterialReadinessItem> materialItems,
            String aiExplanation) {
    }

    public record GanttTask(
            String id,
            String orderNo,
            String title,
            String time,
            int left,
            int width,
            String level,
            String operationName,
            String startTime,
            String endTime) {
    }

    public record ScheduleTaskRow(
            Long id,
            String taskId,
            String orderNo,
            String productCode,
            String productName,
            String operationNo,
            String operationName,
            String resourceCode,
            String resourceName,
            String startTime,
            String endTime,
            double durationHours,
            String level,
            boolean locked,
            String riskText) {
    }

    public record GanttRow(String resource, String load, List<GanttTask> tasks) {
    }

    public record PlanMetric(String label, String value, String hint) {
    }

    public record ImpactRow(String target, String before, String after, String impact) {
    }

    public record PublishImpact(String title, String count, String text, String level) {
    }

    public record PublishRow(String module, String object, String action, String owner, String status) {
    }

    public record PublishDraftRow(
            Long id,
            String draftType,
            String module,
            String object,
            String action,
            String owner,
            String status,
            String auditNote) {
    }

    public record PublishCheck(String name, String detail, String status, String level) {
    }

    public record SchedulePlan(
            String planId,
            String planNo,
            String status,
            List<String> selectedOrderIds,
            ReadinessResult readiness,
            List<String> ganttDays,
            List<GanttRow> ganttRows,
            List<PlanMetric> scheduleMetrics,
            List<PlanMetric> adjustedMetrics,
            List<ImpactRow> impactRows,
            List<PublishImpact> publishImpacts,
            List<PublishRow> publishRows,
            List<PublishCheck> publishChecks,
            AiExplanation explanation,
            List<ScheduleTaskRow> taskRows,
            List<String> adjustments) {
    }

    public record PublishDrafts(
            List<PublishDraftRow> productionTasks,
            List<PublishDraftRow> purchaseRequests,
            List<PublishDraftRow> warehousePrepares,
            List<PublishDraftRow> salesNotices) {
    }

    public record AdjustmentHistory(
            Long id,
            String taskId,
            String adjustmentType,
            String impactText,
            String operatorName,
            String createdAt) {
    }

    public record PlanVersion(
            Long id,
            int versionNo,
            String versionType,
            String operatorName,
            String remark,
            String createdAt) {
    }

    public record LockRequest(String taskId, boolean locked, String reason, String operatorName) {
    }

    public record AiSuggestion(
            Long id,
            String suggestionType,
            String title,
            String detail,
            String impactText,
            String status,
            String createdAt) {
    }

    public record AiExplanation(
            String summary,
            List<String> basis,
            List<RiskItem> risks,
            List<String> suggestions,
            String text) {
    }

    public record PublishResult(
            String planId,
            String status,
            String message,
            List<PublishRow> rows,
            List<PublishCheck> checks,
            PublishDrafts drafts) {
    }
}
