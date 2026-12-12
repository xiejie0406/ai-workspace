package com.yupi.yuaiagent.knowflow.erp.product.model;

import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiFile;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiSession;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttachment;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttributeTemplate;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttributeValue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCategory;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCustomerPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductDedupCandidate;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductDedupDecision;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportAuditLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportError;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportMapping;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportRow;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportTask;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductParseLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityIssue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductSupplierPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductUnit;

import java.util.Map;
import java.util.List;

public final class ProductAssistantModels {

    private ProductAssistantModels() {
    }

    public record ProductImportOverview(
            ProductImportTask task,
            List<ErpAiFile> files,
            List<ProductImportMapping> mappings,
            List<ProductImportRow> rows,
            List<ProductImportError> errors,
            List<ProductDedupCandidate> dedupCandidates,
            List<ProductDedupDecision> dedupDecisions,
            List<ProductImportAuditLog> auditLogs,
            DedupDecisionSummary dedupSummary
    ) {
    }

    public record DedupDecisionSummary(
            Long totalCandidateCount,
            Long pendingCandidateCount,
            Long highRiskPendingCount,
            Long supervisorRequiredCount,
            Long supervisorApprovedCount
    ) {
    }

    public record ProductImportSessionDetail(
            ErpAiSession session,
            List<ProductImportTask> tasks
    ) {
    }

    public record ProductListResult(
            List<Product> records,
            Long total,
            Integer pageNo,
            Integer pageSize
    ) {
    }

    public record ProductOptions(
            List<String> productTypes,
            List<String> categoryNames,
            List<String> units,
            List<String> statuses
    ) {
    }

    public record ProductGovernanceSummary(
            Long productCount,
            Long categoryCount,
            Long unitCount,
            Long customerPartCount,
            Long supplierPartCount,
            Long attachmentCount,
            Long openQualityIssueCount,
            Integer qualityScore,
            List<CategoryTreeNode> categories,
            List<ProductUnit> units,
            List<ProductAttributeTemplate> attributeTemplates,
            List<ProductQualityIssue> qualityIssues
    ) {
    }

    public record ProductDetailBundle(
            Product product,
            List<ProductAttributeValue> attributes,
            List<ProductCustomerPart> customerParts,
            List<ProductSupplierPart> supplierParts,
            List<ProductAttachment> attachments,
            List<ProductQualityIssue> qualityIssues,
            List<ProductImportAuditLog> auditLogs,
            ProductImportTask sourceTask,
            List<ProductImportAuditLog> sourceTaskAuditLogs
    ) {
    }

    public record CategoryTreeNode(
            Long id,
            Long parentId,
            String categoryCode,
            String categoryName,
            Integer level,
            Integer sortOrder,
            String status,
            Long productCount,
            List<CategoryTreeNode> children
    ) {
    }

    public record ProductAiSuggestion(
            String type,
            String title,
            String severity,
            String message,
            String action,
            Map<String, Object> payload
    ) {
    }

    public record SimilarProduct(
            Product product,
            java.math.BigDecimal score,
            String reason
    ) {
    }

    public record ProductActionResult(
            String action,
            String status,
            String message,
            Product product,
            ProductListResult productList
    ) {
    }

    public record AiChatMessage(
            String role,
            String content
    ) {
    }

    public record AiActionItem(
            String actionId,
            String intent,
            String title,
            String description,
            Map<String, Object> payload,
            java.math.BigDecimal confidence,
            Boolean needsConfirm,
            String aiReason
    ) {
    }

    public record AiChatRequest(
            Long taskId,
            String scope,
            Long productId,
            String message,
            List<AiChatMessage> history
    ) {
    }

    public record AiChatResponse(
            String replyText,
            List<AiActionItem> actions,
            Boolean needsConfirm,
            ProductImportOverview taskOverview
    ) {
    }

    public record ActionExecuteRequest(
            String actionId,
            Long userId
    ) {
    }

    public record ActionRevertRequest(
            String actionId,
            Long userId
    ) {
    }

    public record ProductFileParseLogBundle(
            ErpAiFile file,
            List<ProductParseLog> parseLogs
    ) {
    }
}
