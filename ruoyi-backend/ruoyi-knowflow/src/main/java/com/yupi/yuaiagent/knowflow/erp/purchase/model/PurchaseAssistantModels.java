package com.yupi.yuaiagent.knowflow.erp.purchase.model;

import java.util.List;

public final class PurchaseAssistantModels {

    private PurchaseAssistantModels() {
    }

    public record PurchaseOverview(
            String taskId,
            PurchaseInquiry inquiry,
            List<PurchaseLine> lines,
            List<SupplierContact> suppliers,
            List<PurchaseOffer> supplierOffers,
            List<PlatformOffer> platformOffers,
            List<DraftLine> draftLines,
            List<RiskNote> risks,
            List<String> auditTrail
    ) {
    }

    public record PurchaseInquiry(
            String inquiryNo,
            String sourceType,
            String requestText,
            String status,
            String buyer,
            String createdAt
    ) {
    }

    public record PurchaseLine(
            Long id,
            String requestedName,
            Double quantity,
            String unit,
            String specText,
            String productCode,
            String matchedProduct,
            Integer confidence,
            String matchStatus,
            SelectedOffer selectedOffer
    ) {
    }

    public record SupplierContact(
            Long id,
            Long lineId,
            String name,
            String contact,
            String channel,
            String qq,
            String wechat,
            String email,
            String status
    ) {
    }

    public record PurchaseOffer(
            String id,
            Long lineId,
            String source,
            String supplier,
            Double unitPrice,
            Integer leadTimeDays,
            Integer confidence,
            String replySnapshot
    ) {
    }

    public record PlatformOffer(
            String id,
            Long lineId,
            String platform,
            String title,
            String shop,
            Double unitPrice,
            Integer similarity,
            String sourceUrl
    ) {
    }

    public record SelectedOffer(
            String id,
            Long lineId,
            String source,
            String supplier,
            String platform,
            String title,
            String shop,
            Double unitPrice,
            Integer leadTimeDays,
            Integer confidence
    ) {
    }

    public record DraftLine(
            Long lineId,
            String supplier,
            String itemName,
            Double quantity,
            String unit,
            Double unitPrice,
            Double amount,
            String source
    ) {
    }

    public record RiskNote(
            String level,
            String title,
            String text
    ) {
    }

    public record PurchaseActionResult(
            String message,
            PurchaseOverview overview
    ) {
    }

    public record PurchaseChatResult(
            String replyText,
            boolean needsConfirm,
            PurchaseOverview overview
    ) {
    }

    public record RpaContactTask(
            Long id,
            String taskId,
            Long lineId,
            String supplierName,
            String channel,
            String rpaMode,
            String requestText,
            String status,
            String createdAt
    ) {
    }
}
