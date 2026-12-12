package com.yupi.yuaiagent.knowflow.erp.dashboard.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ErpDashboardModels {

    public record ErpDashboardOverview(
            List<DashboardMetric> metrics,
            List<TodoItem> todoItems,
            List<RecentAiTask> recentAiTasks,
            List<RecentBusinessDoc> recentBusinessDocs,
            LocalDateTime refreshedAt
    ) {
    }

    public record DashboardMetric(
            String key,
            String label,
            long value,
            String unit,
            String hint,
            String level,
            String targetPath,
            Map<String, String> targetQuery
    ) {
    }

    public record TodoItem(
            String key,
            String title,
            String type,
            long count,
            String priority,
            String description,
            String targetPath,
            Map<String, String> targetQuery
    ) {
    }

    public record RecentAiTask(
            String id,
            String taskNo,
            String taskType,
            String status,
            String statusLabel,
            long successCount,
            long failedCount,
            String targetType,
            String targetNo,
            String targetPath,
            Map<String, String> targetQuery,
            String failureReason,
            LocalDateTime updatedAt
    ) {
    }

    public record RecentBusinessDoc(
            String id,
            String docNo,
            String docType,
            String title,
            String customerName,
            String status,
            String statusLabel,
            BigDecimal amount,
            String targetPath,
            Map<String, String> targetQuery,
            LocalDateTime updatedAt
    ) {
    }
}
