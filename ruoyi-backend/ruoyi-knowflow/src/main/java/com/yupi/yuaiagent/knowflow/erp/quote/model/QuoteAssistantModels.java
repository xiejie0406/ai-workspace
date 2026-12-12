package com.yupi.yuaiagent.knowflow.erp.quote.model;

import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomer;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerContact;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerQuoteProfile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpProformaInvoice;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpProformaInvoiceLine;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAcceptance;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAcceptanceAttachment;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAiAction;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteApprovalPolicy;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteCustomerAction;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteEsignCallback;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteEsignRequest;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteExtractedField;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteFieldCorrection;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteApproval;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAuditLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteFile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteLine;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteMatchCandidate;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteParseJob;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuotePriceCalcLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuotePriceSnapshot;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteReviewTask;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteShareLink;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteSourceDocument;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategyRule;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategyVersion;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteTemplate;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteTemplateBlock;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrder;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrderLine;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningOrder;

import java.util.List;

public final class QuoteAssistantModels {

    private QuoteAssistantModels() {
    }

    public record CustomerOverview(
            ErpCustomer customer,
            List<ErpCustomerContact> contacts,
            ErpCustomerQuoteProfile quoteProfile,
            List<ErpQuote> recentQuotes
    ) {
    }

    public record QuoteOverview(
            ErpQuote quote,
            ErpCustomer customer,
            ErpCustomerQuoteProfile customerQuoteProfile,
            List<ErpQuoteLine> lines,
            List<ErpQuoteFile> files,
            List<ErpQuoteApproval> approvals,
            List<ErpQuotePriceCalcLog> priceLogs,
            List<ErpQuoteAuditLog> auditLogs,
            List<ErpQuoteAcceptance> acceptances,
            List<ErpQuoteAcceptanceAttachment> acceptanceAttachments,
            List<ErpSalesOrder> salesOrders,
            List<ErpQuoteAiAction> aiActions,
            List<ErpQuoteSourceDocument> sourceDocuments,
            List<ErpQuoteMatchCandidate> matchCandidates,
            List<ErpQuoteParseJob> parseJobs,
            List<ErpQuoteExtractedField> extractedFields,
            List<ErpQuoteReviewTask> reviewTasks,
            List<ErpQuoteFieldCorrection> fieldCorrections,
            List<ErpQuotePriceSnapshot> priceSnapshots,
            List<ErpQuoteShareLink> shareLinks,
            List<ErpQuoteCustomerAction> customerActions,
            List<ErpQuoteEsignRequest> esignRequests
    ) {
    }

    public record QuoteStageChecklist(
            String batch,
            String stage,
            String status,
            String result
    ) {
    }

    public record ProformaInvoiceOverview(
            ErpProformaInvoice invoice,
            List<ErpProformaInvoiceLine> lines
    ) {
    }

    public record SalesOrderOverview(
            ErpSalesOrder order,
            List<ErpSalesOrderLine> lines
    ) {
    }

    public record SalesOrderDraftOverview(
            ErpSalesOrder order,
            List<ErpSalesOrderLine> lines,
            List<ErpQuoteAuditLog> auditLogs,
            List<PlanningOrder> planningOrders
    ) {
    }

    public record PushToOrderPoolResult(
            SalesOrderDraftOverview draft,
            List<PlanningOrder> createdOrders,
            int createdCount,
            String message
    ) {
    }

    public record QuoteAiChatResult(
            String replyText,
            boolean needsConfirm,
            List<ErpQuoteAiAction> actions,
            QuoteOverview quoteOverview
    ) {
    }

    public record QuoteTemplateOption(
            List<ErpQuoteTemplate> templates,
            List<ErpQuoteTemplateBlock> blocks
    ) {
    }

    public record QuoteStrategyRuleOverview(
            List<ErpQuoteStrategyRule> rules
    ) {
    }

    public record QuotePhase4Dashboard(
            QuoteOverview quoteOverview,
            List<ErpQuoteStrategyVersion> strategyVersions,
            List<ErpQuoteApprovalPolicy> approvalPolicies,
            List<ErpQuoteEsignCallback> esignCallbacks,
            QuotePhase4Metrics metrics
    ) {
    }

    public record QuotePhase4Metrics(
            long sourceDocumentCount,
            long pendingReviewCount,
            long correctedFieldCount,
            long matchedLineCount,
            long totalLineCount,
            long activeShareLinkCount,
            long customerActionCount,
            long priceSnapshotCount
    ) {
    }

    public record QuoteStrategySimulationResult(
            Long quoteId,
            String strategyCode,
            Long strategyVersionId,
            String strategyVersionName,
            List<QuoteStrategySimulationLine> lines,
            String summary
    ) {
    }

    public record QuoteStrategySimulationLine(
            Long lineId,
            Integer lineNo,
            String productName,
            String costSource,
            java.math.BigDecimal oldUnitPrice,
            java.math.BigDecimal newUnitPrice,
            java.math.BigDecimal oldMarginRate,
            java.math.BigDecimal newMarginRate,
            String explanation
    ) {
    }

    public record QuoteCustomerPortalView(
            ErpQuoteShareLink shareLink,
            ErpQuote quote,
            ErpCustomer customer,
            List<ErpQuoteLine> lines,
            List<ErpQuoteFile> outputFiles,
            List<ErpQuoteCustomerAction> customerActions
    ) {
    }
}
