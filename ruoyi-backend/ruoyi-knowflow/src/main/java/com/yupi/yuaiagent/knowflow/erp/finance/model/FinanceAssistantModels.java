package com.yupi.yuaiagent.knowflow.erp.finance.model;

import java.util.List;

public final class FinanceAssistantModels {

    private FinanceAssistantModels() {
    }

    public record FinanceStageChecklist(
            String phase,
            String stage,
            String status,
            String result
    ) {
    }

    public record FinanceMetric(
            String label,
            String value,
            String hint
    ) {
    }

    public record FinanceOverview(
            List<FinanceMetric> metrics,
            List<FinanceRisk> risks,
            List<FinanceStageChecklist> implementationPlan
    ) {
    }

    public record FinanceReceivable(
            Long id,
            String customerName,
            String sourceNo,
            String invoiceNo,
            String dueDate,
            String amount,
            String receivedAmount,
            String unpaidAmount,
            Integer ageDays,
            String status
    ) {
    }

    public record FinancePayable(
            Long id,
            String supplierName,
            String sourceNo,
            String invoiceNo,
            String dueDate,
            String amount,
            String paidAmount,
            String unpaidAmount,
            String paymentTerm,
            String status
    ) {
    }

    public record FinanceCashflow(
            Long id,
            String cashflowNo,
            String counterparty,
            String direction,
            String amount,
            String occurredDate,
            String summary,
            String matchedDocumentNo,
            String matchConfidence,
            String differenceAmount,
            String status
    ) {
    }

    public record FinanceInvoice(
            Long id,
            String invoiceNo,
            String counterparty,
            String invoiceType,
            String amount,
            String issueDate,
            String status,
            String linkedDocumentNo,
            String riskNote
    ) {
    }

    public record FinanceRisk(
            Long id,
            String riskType,
            String counterparty,
            String sourceNo,
            String amount,
            String level,
            String suggestion,
            String owner
    ) {
    }

    public record FinanceMatchSuggestion(
            Long id,
            String suggestionNo,
            String cashflowNo,
            String counterparty,
            String direction,
            String amount,
            String targetType,
            String matchedDocumentNo,
            String targetAmount,
            Integer score,
            String confidence,
            String differenceAmount,
            List<String> matchReasons,
            List<String> riskFlags,
            String status,
            String suggestion
    ) {
    }

    public record FinanceReconciliationLine(
            Long id,
            String lineType,
            String sourceNo,
            String sourceName,
            String amount,
            String matchConfidence,
            String differenceAmount,
            String note
    ) {
    }

    public record FinanceReconciliationDraft(
            Long reconciliationId,
            String reconciliationNo,
            String reconciliationType,
            String status,
            String totalAmount,
            String differenceAmount,
            String differenceReason,
            String operatorName,
            List<String> cashflowNos,
            List<FinanceReconciliationLine> lines,
            List<String> riskFlags,
            String auditNote,
            List<String> availableActions,
            List<FinanceAuditLog> auditLogs
    ) {
    }

    public record FinanceAuditLog(
            Long id,
            String sourceType,
            Long sourceId,
            String sourceNo,
            String action,
            String beforeText,
            String afterText,
            String operatorName,
            Long operatorUserId,
            String operatorRoles,
            String requestId,
            String clientIp,
            String createdAt
    ) {
    }

    public record FinanceAiReply(
            String answer,
            List<String> sources,
            List<String> nextActions
    ) {
    }

    public record FinanceAiCitation(
            String sourceType,
            Long sourceId,
            String sourceNo,
            String title,
            String fieldName,
            String fieldValue,
            Integer confidence
    ) {
    }

    public record FinanceAiAction(
            String actionType,
            String actionLabel,
            Boolean requiresConfirmation
    ) {
    }

    public record FinanceSourcedAiReply(
            String answer,
            List<FinanceAiCitation> citations,
            List<FinanceAiAction> actions
    ) {
    }

    public record FinanceFileRecord(
            Long id,
            String originalName,
            String fileType,
            Long fileSize,
            String filePurpose,
            String parseStatus,
            String parseSummary
    ) {
    }

    public record FinanceApproval(
            Long id,
            String approvalNo,
            String approvalType,
            String sourceNo,
            String amount,
            String status,
            String reason,
            String applicantName,
            String approverName
    ) {
    }

    public record FinanceExportTask(
            Long id,
            String exportNo,
            String exportType,
            String exportStatus,
            String fileName,
            String summary
    ) {
    }

    public record ExportDownload(
            String fileName,
            String contentType,
            byte[] content
    ) {
    }

    public record FinanceImportBatch(
            Long id,
            String batchNo,
            String sourceType,
            Long sourceFileId,
            String sourceFileName,
            String status,
            Integer totalRows,
            Integer successRows,
            Integer failedRows,
            Integer duplicateRows,
            String errorSummary,
            String createdByName,
            String reviewedByName,
            String createdAt,
            String reviewedAt
    ) {
    }

    public record FinanceParseResult(
            Long id,
            Long batchId,
            Long sourceFileId,
            Integer rowNo,
            String documentType,
            String rawText,
            String parsedJson,
            String normalizedJson,
            Integer confidence,
            String status,
            String reviewNote
    ) {
    }

    public record FinanceRuleConfig(
            Long id,
            String ruleKey,
            String ruleName,
            String ruleType,
            String ruleJson,
            Boolean enabled,
            Integer version,
            String updatedByName,
            String updatedAt
    ) {
    }

    public record FinanceRulePreview(
            String ruleKey,
            Integer beforeScore,
            Integer afterScore,
            List<String> reasons,
            List<String> risks
    ) {
    }

    public record FinanceRiskDetail(
            Long id,
            String riskType,
            String counterparty,
            String sourceNo,
            String amount,
            String level,
            String status,
            String suggestion,
            String owner,
            Long assignedToUserId,
            String assignedToName,
            String resolvedAt,
            String closedAt,
            List<FinanceRiskAction> actions
    ) {
    }

    public record FinanceRiskAction(
            Long id,
            Long riskId,
            String action,
            String beforeStatus,
            String afterStatus,
            Long operatorUserId,
            String operatorName,
            String note,
            Long attachmentFileId,
            String requestId,
            String createdAt
    ) {
    }
}
