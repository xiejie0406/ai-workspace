package com.yupi.yuaiagent.knowflow.erp.finance.controller;

import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiReply;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceImportBatch;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceApproval;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAuditLog;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceCashflow;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceExportTask;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceFileRecord;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceInvoice;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceMatchSuggestion;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceOverview;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinancePayable;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceParseResult;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceReceivable;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceReconciliationDraft;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRisk;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRiskAction;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRiskDetail;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRuleConfig;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRulePreview;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceSourcedAiReply;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceStageChecklist;
import com.yupi.yuaiagent.knowflow.erp.finance.service.FinanceAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow")
@Tag(name = "ERP AI 财务助手", description = "收款、付款、核销、发票、账龄风险和对账差异接口")
public class FinanceAssistantController {

    @Resource
    private FinanceAssistantService financeAssistantService;

    @Operation(summary = "财务助手工作台概览")
    @GetMapping("/erp-ai/finance/overview")
    public FinanceOverview overview() {
        return financeAssistantService.overview();
    }

    @Operation(summary = "查询应收列表")
    @GetMapping("/erp/finance/receivables")
    public List<FinanceReceivable> receivables(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return financeAssistantService.listReceivables(keyword, status);
    }

    @Operation(summary = "查询应付列表")
    @GetMapping("/erp/finance/payables")
    public List<FinancePayable> payables(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return financeAssistantService.listPayables(keyword, status);
    }

    @Operation(summary = "查询收付款流水")
    @GetMapping("/erp/finance/cashflows")
    public List<FinanceCashflow> cashflows(@RequestParam(required = false) String direction) {
        return financeAssistantService.listCashflows(direction);
    }

    @Operation(summary = "查询发票列表")
    @GetMapping("/erp/finance/invoices")
    public List<FinanceInvoice> invoices(@RequestParam(required = false) String status) {
        return financeAssistantService.listInvoices(status);
    }

    @Operation(summary = "查询财务风险队列")
    @GetMapping("/erp/finance/risks")
    public List<FinanceRisk> risks(@RequestParam(required = false) String level) {
        return financeAssistantService.listRisks(level);
    }

    @Operation(summary = "生成收付款匹配建议")
    @PostMapping("/erp/finance/match-suggestions")
    public List<FinanceMatchSuggestion> matchSuggestions(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.matchSuggestions(body == null ? Map.of() : body);
    }

    @Operation(summary = "创建核销草稿")
    @PostMapping("/erp/finance/reconciliations")
    public FinanceReconciliationDraft createReconciliation(@RequestBody Map<String, Object> body) {
        return financeAssistantService.createReconciliation(body);
    }

    @Operation(summary = "查询核销草稿和记录")
    @GetMapping("/erp/finance/reconciliations")
    public List<FinanceReconciliationDraft> reconciliations(@RequestParam(required = false) String status) {
        return financeAssistantService.listReconciliations(status);
    }

    @Operation(summary = "查询核销详情")
    @GetMapping("/erp/finance/reconciliations/{reconciliationId}")
    public FinanceReconciliationDraft reconciliationDetail(@PathVariable Long reconciliationId) {
        return financeAssistantService.getReconciliationDetail(reconciliationId);
    }

    @Operation(summary = "修改核销草稿")
    @PutMapping("/erp/finance/reconciliations/{reconciliationId}")
    public FinanceReconciliationDraft updateReconciliation(
            @PathVariable Long reconciliationId,
            @RequestBody Map<String, Object> body) {
        return financeAssistantService.updateReconciliation(reconciliationId, body);
    }

    @Operation(summary = "提交核销复核")
    @PostMapping("/erp/finance/reconciliations/{reconciliationId}/submit")
    public FinanceReconciliationDraft submitReconciliation(@PathVariable Long reconciliationId) {
        return financeAssistantService.submitReconciliation(reconciliationId);
    }

    @Operation(summary = "驳回核销草稿")
    @PostMapping("/erp/finance/reconciliations/{reconciliationId}/reject")
    public FinanceReconciliationDraft rejectReconciliation(
            @PathVariable Long reconciliationId,
            @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.rejectReconciliation(reconciliationId, body == null ? Map.of() : body);
    }

    @Operation(summary = "作废核销草稿")
    @PostMapping("/erp/finance/reconciliations/{reconciliationId}/cancel")
    public FinanceReconciliationDraft cancelReconciliation(
            @PathVariable Long reconciliationId,
            @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.cancelReconciliation(reconciliationId, body == null ? Map.of() : body);
    }

    @Operation(summary = "人工确认核销")
    @PostMapping("/erp/finance/reconciliations/{reconciliationId}/confirm")
    public FinanceReconciliationDraft confirmReconciliation(@PathVariable Long reconciliationId) {
        return financeAssistantService.confirmReconciliation(reconciliationId);
    }

    @Operation(summary = "查询核销审计日志")
    @GetMapping("/erp/finance/reconciliations/{reconciliationId}/audit-logs")
    public List<FinanceAuditLog> reconciliationAuditLogs(@PathVariable Long reconciliationId) {
        return financeAssistantService.listAuditLogs("reconciliation", reconciliationId);
    }

    @Operation(summary = "导入收付款流水")
    @PostMapping(value = "/erp/finance/cashflows/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FinanceFileRecord importCashflows(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String purpose) {
        return financeAssistantService.importCashflows(file, purpose);
    }

    @Operation(summary = "上传并识别财务文件")
    @PostMapping(value = "/erp/finance/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FinanceFileRecord uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String purpose) {
        return financeAssistantService.uploadFinanceFile(file, purpose);
    }

    @Operation(summary = "创建财务审批")
    @PostMapping("/erp/finance/approvals")
    public FinanceApproval createApproval(@RequestBody Map<String, Object> body) {
        return financeAssistantService.createApproval(body);
    }

    @Operation(summary = "通过财务审批")
    @PostMapping("/erp/finance/approvals/{approvalId}/approve")
    public FinanceApproval approve(@PathVariable Long approvalId, @RequestBody Map<String, Object> body) {
        return financeAssistantService.approve(approvalId, body);
    }

    @Operation(summary = "生成财务导出任务")
    @PostMapping("/erp/finance/exports")
    public FinanceExportTask export(@RequestBody Map<String, Object> body) {
        return financeAssistantService.createExport(body);
    }

    @Operation(summary = "下载财务导出文件")
    @GetMapping("/erp/finance/exports/{taskId}/download")
    public ResponseEntity<byte[]> downloadExport(@PathVariable Long taskId) {
        FinanceAssistantService.ExportDownload download = financeAssistantService.downloadExport(taskId);
        String encoded = URLEncoder.encode(download.fileName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(download.contentType()))
                .body(download.content());
    }

    @Operation(summary = "创建并解析财务导入批次")
    @PostMapping(value = "/erp/finance/import-batches", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FinanceImportBatch createImportBatch(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "bank_statement") String sourceType) {
        return financeAssistantService.createImportBatch(file, sourceType);
    }

    @Operation(summary = "查询财务导入批次")
    @GetMapping("/erp/finance/import-batches")
    public List<FinanceImportBatch> importBatches(@RequestParam(required = false) String status) {
        return financeAssistantService.listImportBatches(status);
    }

    @Operation(summary = "查询导入批次解析结果")
    @GetMapping("/erp/finance/import-batches/{batchId}/parse-results")
    public List<FinanceParseResult> parseResults(@PathVariable Long batchId) {
        return financeAssistantService.listParseResults(batchId);
    }

    @Operation(summary = "复核导入批次")
    @PostMapping("/erp/finance/import-batches/{batchId}/review")
    public FinanceImportBatch reviewImportBatch(
            @PathVariable Long batchId,
            @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.reviewImportBatch(batchId, body == null ? Map.of() : body);
    }

    @Operation(summary = "导入已复核财务数据")
    @PostMapping("/erp/finance/import-batches/{batchId}/import")
    public FinanceImportBatch importReviewedBatch(@PathVariable Long batchId) {
        return financeAssistantService.importReviewedBatch(batchId);
    }

    @Operation(summary = "查询财务规则")
    @GetMapping("/erp/finance/rules")
    public List<FinanceRuleConfig> rules(@RequestParam(required = false) String ruleType) {
        return financeAssistantService.listRules(ruleType);
    }

    @Operation(summary = "启用财务规则")
    @PostMapping("/erp/finance/rules/{ruleKey}/enable")
    public FinanceRuleConfig enableRule(@PathVariable String ruleKey) {
        return financeAssistantService.setRuleEnabled(ruleKey, true);
    }

    @Operation(summary = "禁用财务规则")
    @PostMapping("/erp/finance/rules/{ruleKey}/disable")
    public FinanceRuleConfig disableRule(@PathVariable String ruleKey) {
        return financeAssistantService.setRuleEnabled(ruleKey, false);
    }

    @Operation(summary = "预览财务规则效果")
    @PostMapping("/erp/finance/rules/preview")
    public FinanceRulePreview previewRule(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.previewRule(body == null ? Map.of() : body);
    }

    @Operation(summary = "分派财务风险")
    @PostMapping("/erp/finance/risks/{riskId}/assign")
    public FinanceRiskDetail assignRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "assign", body == null ? Map.of() : body);
    }

    @Operation(summary = "记录风险处理进展")
    @PostMapping("/erp/finance/risks/{riskId}/process")
    public FinanceRiskDetail processRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "process", body == null ? Map.of() : body);
    }

    @Operation(summary = "标记风险已解决")
    @PostMapping("/erp/finance/risks/{riskId}/resolve")
    public FinanceRiskDetail resolveRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "resolve", body == null ? Map.of() : body);
    }

    @Operation(summary = "关闭财务风险")
    @PostMapping("/erp/finance/risks/{riskId}/close")
    public FinanceRiskDetail closeRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "close", body == null ? Map.of() : body);
    }

    @Operation(summary = "忽略财务风险")
    @PostMapping("/erp/finance/risks/{riskId}/ignore")
    public FinanceRiskDetail ignoreRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "ignore", body == null ? Map.of() : body);
    }

    @Operation(summary = "重开财务风险")
    @PostMapping("/erp/finance/risks/{riskId}/reopen")
    public FinanceRiskDetail reopenRisk(@PathVariable Long riskId, @RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.handleRisk(riskId, "reopen", body == null ? Map.of() : body);
    }

    @Operation(summary = "生成催收清单")
    @PostMapping("/erp/finance/reports/collection-list")
    public FinanceExportTask collectionList(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.createReport("collection", body == null ? Map.of() : body);
    }

    @Operation(summary = "生成客户对账单")
    @PostMapping("/erp/finance/reports/customer-statement")
    public FinanceExportTask customerStatement(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.createReport("customer_statement", body == null ? Map.of() : body);
    }

    @Operation(summary = "生成供应商对账单")
    @PostMapping("/erp/finance/reports/supplier-statement")
    public FinanceExportTask supplierStatement(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.createReport("supplier_statement", body == null ? Map.of() : body);
    }

    @Operation(summary = "生成付款计划")
    @PostMapping("/erp/finance/reports/payment-plan")
    public FinanceExportTask paymentPlan(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.createReport("payment_plan", body == null ? Map.of() : body);
    }

    @Operation(summary = "生成财务日报")
    @PostMapping("/erp/finance/reports/daily")
    public FinanceExportTask dailyReport(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.createReport("finance_daily", body == null ? Map.of() : body);
    }

    @Operation(summary = "解释财务匹配建议")
    @PostMapping("/erp-ai/finance/explain-match")
    public FinanceAiReply explainMatch(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.explainMatch(body == null ? Map.of() : body);
    }

    @Operation(summary = "带引用来源的财务助手问答")
    @PostMapping("/erp-ai/finance/chat-with-sources")
    public FinanceSourcedAiReply chatWithSources(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.chatWithSources(body == null ? Map.of() : body);
    }

    @Operation(summary = "解释核销建议")
    @PostMapping("/erp-ai/finance/reconcile-explain")
    public FinanceSourcedAiReply reconcileExplain(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.reconcileExplain(body == null ? Map.of() : body);
    }

    @Operation(summary = "解释风险原因")
    @PostMapping("/erp-ai/finance/risk-explain")
    public FinanceSourcedAiReply riskExplain(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.riskExplain(body == null ? Map.of() : body);
    }

    @Operation(summary = "解释对账差异")
    @PostMapping("/erp-ai/finance/statement-diff")
    public FinanceSourcedAiReply statementDiff(@RequestBody(required = false) Map<String, Object> body) {
        return financeAssistantService.statementDiff(body == null ? Map.of() : body);
    }
}
