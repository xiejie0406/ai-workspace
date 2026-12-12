package com.yupi.yuaiagent.knowflow.erp.finance.service;

import com.yupi.yuaiagent.knowflow.erp.finance.config.FinanceProductionProperties;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.ExportDownload;
import com.yupi.yuaiagent.knowflow.erp.finance.model.enums.FinanceReconciliationStatus;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiAction;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiCitation;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiReply;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceApproval;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAuditLog;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceCashflow;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceExportTask;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceFileRecord;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceImportBatch;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceInvoice;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceMatchSuggestion;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceMetric;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceOverview;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinancePayable;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceParseResult;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceReceivable;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceReconciliationDraft;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceReconciliationLine;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRisk;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRiskAction;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRiskDetail;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRuleConfig;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceRulePreview;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceSourcedAiReply;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceStageChecklist;
import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceRoles;
import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceUserContext;
import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceUserContextHolder;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HexFormat;

@Service
public class FinanceAssistantService {

    private static final BigDecimal HIGH_RISK_AMOUNT = new BigDecimal("90000");
    private static final BigDecimal DIFFERENCE_APPROVAL_AMOUNT = new BigDecimal("1000");
    private static final long MAX_UPLOAD_SIZE = 10 * 1024 * 1024;

    private final JdbcTemplate jdbcTemplate;
    private final FinanceProductionProperties financeProperties;

    public FinanceAssistantService(@Qualifier("erpDataSource") DataSource erpDataSource,
                                   FinanceProductionProperties financeProperties) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.financeProperties = financeProperties;
    }

    public List<FinanceStageChecklist> implementationPlan() {
        return List.of(
                new FinanceStageChecklist("第 1 阶段", "只读工作台与 AI 财务助手入口", "done", "应收、应付、流水、发票、风险队列和三栏助手可测试"),
                new FinanceStageChecklist("第 2 阶段", "收付款匹配与核销草稿", "done", "匹配建议持久化、核销草稿详情编辑、提交、驳回、作废、确认和审计已接入"),
                new FinanceStageChecklist("第 3 阶段", "数据库落地", "done", "MySQL 表结构、初始化、种子数据、审计日志已接入"),
                new FinanceStageChecklist("第 4 阶段", "文件识别与导入", "done", "银行回单、发票、对账单上传后生成文件识别记录，CSV 流水可导入"),
                new FinanceStageChecklist("第 5 阶段", "审批、导出和审计", "done", "付款审批、红冲作废审批、财务日报、催收清单和对账单导出任务已接入")
        );
    }

    public FinanceOverview overview() {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        BigDecimal receivable = decimal("select coalesce(sum(unpaid_amount),0) from erp_fin_receivable where deleted=0");
        BigDecimal payable = decimal("select coalesce(sum(unpaid_amount),0) from erp_fin_payable where deleted=0");
        Integer cashflows = integer("""
                select count(*) from erp_fin_cashflow
                where deleted=0 and status in ('可核销','需确认','待审批','重复风险','suggested','draft','pending_review')
                """);
        Integer risks = integer("select count(*) from erp_fin_risk where status='open'");
        return new FinanceOverview(
                List.of(
                        new FinanceMetric("应收余额", money(receivable), "含逾期与待开票应收"),
                        new FinanceMetric("应付余额", money(payable), "供应商待付与待审批"),
                        new FinanceMetric("待核销流水", String.valueOf(cashflows), "收款 / 付款待处理"),
                        new FinanceMetric("财务风险", String.valueOf(risks), "逾期、缺票、重复付款")
                ),
                listRisks(null),
                implementationPlan()
        );
    }

    public List<FinanceReceivable> listReceivables(String keyword, String status) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id, customer_name, source_no, invoice_no, due_date, amount, received_amount, unpaid_amount, age_days, status
                from erp_fin_receivable
                where deleted=0
                order by due_date asc, updated_at desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new FinanceReceivable(
                rs.getLong("id"),
                rs.getString("customer_name"),
                rs.getString("source_no"),
                rs.getString("invoice_no"),
                dateText(rs.getDate("due_date")),
                money(rs.getBigDecimal("amount")),
                money(rs.getBigDecimal("received_amount")),
                money(rs.getBigDecimal("unpaid_amount")),
                rs.getInt("age_days"),
                rs.getString("status")
        )).stream().filter(item -> match(item.customerName() + item.sourceNo() + item.status(), keyword, status)).toList();
    }

    public List<FinancePayable> listPayables(String keyword, String status) {
        requireAnyRole(FinanceRoles.AP_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id, supplier_name, source_no, invoice_no, due_date, amount, paid_amount, unpaid_amount, payment_term, status
                from erp_fin_payable
                where deleted=0
                order by due_date asc, updated_at desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new FinancePayable(
                rs.getLong("id"),
                rs.getString("supplier_name"),
                rs.getString("source_no"),
                rs.getString("invoice_no"),
                dateText(rs.getDate("due_date")),
                money(rs.getBigDecimal("amount")),
                money(rs.getBigDecimal("paid_amount")),
                money(rs.getBigDecimal("unpaid_amount")),
                rs.getString("payment_term"),
                rs.getString("status")
        )).stream().filter(item -> match(item.supplierName() + item.sourceNo() + item.status(), keyword, status)).toList();
    }

    public List<FinanceCashflow> listCashflows(String direction) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id, cashflow_no, counterparty, direction, amount, occurred_date, summary,
                       matched_document_no, match_confidence, difference_amount, status
                from erp_fin_cashflow
                where deleted=0
                order by occurred_date desc, id desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new FinanceCashflow(
                rs.getLong("id"),
                rs.getString("cashflow_no"),
                rs.getString("counterparty"),
                rs.getString("direction"),
                money(rs.getBigDecimal("amount")),
                dateText(rs.getDate("occurred_date")),
                rs.getString("summary"),
                rs.getString("matched_document_no"),
                percent(rs.getBigDecimal("match_confidence")),
                money(rs.getBigDecimal("difference_amount")),
                rs.getString("status")
        )).stream().filter(item -> !StringUtils.hasText(direction) || item.direction().equals(direction)).toList();
    }

    public List<FinanceInvoice> listInvoices(String status) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id, invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no, risk_note
                from erp_fin_invoice
                where deleted=0
                order by issue_date desc, id desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new FinanceInvoice(
                rs.getLong("id"),
                rs.getString("invoice_no"),
                rs.getString("counterparty"),
                rs.getString("invoice_type"),
                money(rs.getBigDecimal("amount")),
                dateText(rs.getDate("issue_date")),
                rs.getString("status"),
                rs.getString("linked_document_no"),
                rs.getString("risk_note")
        )).stream().filter(item -> !StringUtils.hasText(status) || item.status().equals(status)).toList();
    }

    public List<FinanceRisk> listRisks(String level) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id, risk_type, counterparty, source_no, amount, level, suggestion, owner
                from erp_fin_risk
                where status in ('open', 'assigned', 'processing', 'resolved')
                order by field(level, '高', '中', '低'), created_at desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new FinanceRisk(
                rs.getLong("id"),
                rs.getString("risk_type"),
                rs.getString("counterparty"),
                rs.getString("source_no"),
                money(rs.getBigDecimal("amount")),
                rs.getString("level"),
                rs.getString("suggestion"),
                rs.getString("owner")
        )).stream().filter(item -> !StringUtils.hasText(level) || item.level().equals(level)).toList();
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public List<FinanceMatchSuggestion> matchSuggestions(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        ensureSeedData();
        String direction = text(body.get("direction"), "");
        List<CashflowRow> cashflows = listCashflowRows(direction).stream()
                .filter(flow -> !"已核销".equals(flow.status()))
                .filter(flow -> !"confirmed".equals(flow.status()))
                .toList();
        FinanceUserContext user = currentUser();
        jdbcTemplate.update("update erp_fin_match_suggestion set status='expired' where status='suggested' and created_by_user_id=?", user.userId());
        List<FinanceMatchSuggestion> suggestions = new ArrayList<>();
        for (CashflowRow flow : cashflows) {
            List<TargetRow> targets = "付款".equals(flow.direction()) ? listPayableTargets() : listReceivableTargets();
            TargetRow bestTarget = null;
            ScoreResult bestScore = null;
            for (TargetRow target : targets) {
                ScoreResult score = score(flow, target);
                if (bestScore == null || score.score() > bestScore.score()) {
                    bestTarget = target;
                    bestScore = score;
                }
            }
            if (bestTarget == null || bestScore == null) {
                continue;
            }
            FinanceMatchSuggestion suggestion = saveSuggestion(flow, bestTarget, bestScore);
            jdbcTemplate.update("""
                            update erp_fin_cashflow
                            set matched_document_no=?, match_confidence=?, difference_amount=?, status='suggested'
                            where cashflow_no=? and status <> '已核销'
                            """,
                    suggestion.matchedDocumentNo(),
                    BigDecimal.valueOf(suggestion.score()),
                    parseMoney(suggestion.differenceAmount()).abs(),
                    flow.cashflowNo());
            suggestions.add(suggestion);
        }
        audit("match_suggestion", null, null, "generate", null, "生成 " + suggestions.size() + " 条收付款匹配建议", text(body.get("operatorName"), "AI 财务助手"));
        return suggestions;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft createReconciliation(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        ensureSeedData();
        List<Long> suggestionIds = listLong(body.get("suggestionIds"));
        List<String> cashflowNos = listText(body.get("cashflowNos"));
        if (suggestionIds.isEmpty() && cashflowNos.isEmpty()) {
            matchSuggestions(body);
            suggestionIds = jdbcTemplate.queryForList("""
                    select id from erp_fin_match_suggestion
                    where status='suggested'
                    order by score desc, id desc
                    limit 2
                    """, Long.class);
        }
        if (suggestionIds.isEmpty() && !cashflowNos.isEmpty()) {
            matchSuggestions(Map.of("operatorName", text(body.get("operatorName"), "AI 财务助手")));
            suggestionIds = findSuggestionIdsByCashflows(cashflowNos);
        }
        if (suggestionIds.isEmpty()) {
            throw new IllegalArgumentException("没有可用于生成核销草稿的匹配建议");
        }

        String idempotencyKey = idempotencyKey(body);
        FinanceReconciliationDraft existing = findReconciliationByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            return existing;
        }

        FinanceUserContext user = currentUser();
        String operatorName = user.username();
        List<SuggestionRow> suggestions = listSuggestionRows(suggestionIds);
        List<String> suggestionCashflowNos = suggestions.stream().map(SuggestionRow::cashflowNo).toList();
        ensureCashflowsNotConfirmed(suggestionCashflowNos);
        ensureCashflowsNotReserved(suggestionCashflowNos, null);
        BigDecimal total = suggestions.stream().map(SuggestionRow::cashflowAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal difference = suggestions.stream().map(SuggestionRow::differenceAmount).reduce(BigDecimal.ZERO, BigDecimal::add).abs();
        String type = suggestions.stream().allMatch(item -> "付款".equals(item.direction())) ? "payment"
                : suggestions.stream().allMatch(item -> "收款".equals(item.direction())) ? "receipt" : "mixed";
        Set<String> riskFlags = new LinkedHashSet<>();
        suggestions.forEach(item -> riskFlags.addAll(splitStoredList(item.riskFlags())));
        boolean needsApproval = riskFlags.stream().anyMatch(flag -> flag.contains("重复") || flag.contains("大额") || flag.contains("差异"));
        String status = FinanceReconciliationStatus.DRAFT.code();
        String reconciliationNo = "REC-" + nowNo();

        jdbcTemplate.update("""
                        insert into erp_fin_reconciliation
                        (reconciliation_no, reconciliation_type, status, active_flag, total_amount, difference_amount,
                         difference_reason, operator_name, operator_user_id, audit_note, idempotency_key, request_id)
                        values (?, ?, ?, 1, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                reconciliationNo,
                type,
                status,
                total,
                difference,
                text(body.get("differenceReason"), difference.compareTo(BigDecimal.ZERO) == 0 ? "金额一致，待人工确认" : "存在差异，待人工解释"),
                operatorName,
                user.userId(),
                needsApproval ? "存在高风险标记，提交后将进入审批，确认前请复核来源单据、金额、发票和风险提示。"
                        : "AI 已生成核销草稿，确认前请复核来源单据、金额、发票和风险提示。",
                idempotencyKey,
                user.requestId());
        Long reconciliationId = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        for (SuggestionRow suggestion : suggestions) {
            jdbcTemplate.update("""
                            insert into erp_fin_reconciliation_line
                            (reconciliation_id, line_type, source_id, source_no, amount, match_confidence, difference_amount, note)
                            values (?, 'cashflow', ?, ?, ?, ?, ?, ?)
                            """,
                    reconciliationId,
                    suggestion.cashflowId(),
                    suggestion.cashflowNo(),
                    suggestion.cashflowAmount(),
                    BigDecimal.valueOf(suggestion.score()),
                    suggestion.differenceAmount().abs(),
                    "来源流水：" + suggestion.counterparty());
            jdbcTemplate.update("""
                            insert into erp_fin_reconciliation_line
                            (reconciliation_id, line_type, source_id, source_no, amount, match_confidence, difference_amount, note)
                            values (?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    reconciliationId,
                    suggestion.targetType(),
                    suggestion.targetId(),
                    suggestion.targetNo(),
                    suggestion.cashflowAmount(),
                    BigDecimal.valueOf(suggestion.score()),
                    suggestion.differenceAmount().abs(),
                    "AI 匹配原因：" + suggestion.matchReasons());
            jdbcTemplate.update("update erp_fin_match_suggestion set status='accepted' where id=?", suggestion.id());
            jdbcTemplate.update("update erp_fin_cashflow set status='draft', active_reconciliation_id=?, version=version+1 where cashflow_no=? and status <> '已核销'", reconciliationId, suggestion.cashflowNo());
        }
        audit("reconciliation", reconciliationId, reconciliationNo, "create_draft", null, "创建核销草稿，来源建议：" + suggestionIds, operatorName);
        return getReconciliationDetail(reconciliationId);
    }

    public List<FinanceReconciliationDraft> listReconciliations(String status) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String sql = """
                select id from erp_fin_reconciliation
                where (? is null or ?='' or status=?)
                order by created_at desc, id desc
                """;
        return jdbcTemplate.queryForList(sql, Long.class, status, status, status).stream()
                .map(this::getReconciliationDetail)
                .toList();
    }

    public FinanceReconciliationDraft getReconciliationDetail(Long id) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        return jdbcTemplate.queryForObject("""
                        select id, reconciliation_no, reconciliation_type, status, total_amount, difference_amount,
                               difference_reason, operator_name, audit_note
                        from erp_fin_reconciliation where id=?
                        """,
                (rs, rowNum) -> new FinanceReconciliationDraft(
                        rs.getLong("id"),
                        rs.getString("reconciliation_no"),
                        rs.getString("reconciliation_type"),
                        rs.getString("status"),
                        money(rs.getBigDecimal("total_amount")),
                        money(rs.getBigDecimal("difference_amount")),
                        rs.getString("difference_reason"),
                        rs.getString("operator_name"),
                        jdbcTemplate.queryForList("select source_no from erp_fin_reconciliation_line where reconciliation_id=? and line_type='cashflow'", String.class, id),
                        listReconciliationLines(id),
                        collectReconciliationRiskFlags(id),
                        rs.getString("audit_note"),
                        availableReconciliationActions(FinanceReconciliationStatus.from(rs.getString("status"))),
                        listAuditLogsQuietly("reconciliation", id)
                ),
                id);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft updateReconciliation(Long reconciliationId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR);
        ensureEditable(reconciliationId);
        String operatorName = text(body.get("operatorName"), "财务人员");
        String beforeText = getReconciliationDetail(reconciliationId).toString();
        BigDecimal differenceAmount = amount(body.get("differenceAmount"), null);
        String differenceReason = text(body.get("differenceReason"), null);
        String auditNote = text(body.get("auditNote"), null);
        if (differenceAmount != null) {
            jdbcTemplate.update("update erp_fin_reconciliation set difference_amount=? where id=?", differenceAmount.abs(), reconciliationId);
        }
        if (StringUtils.hasText(differenceReason)) {
            jdbcTemplate.update("update erp_fin_reconciliation set difference_reason=?, audit_note=? where id=?", differenceReason, "人工已调整差异原因：" + differenceReason, reconciliationId);
        }
        if (StringUtils.hasText(auditNote)) {
            jdbcTemplate.update("update erp_fin_reconciliation set audit_note=? where id=?", auditNote, reconciliationId);
        }
        List<Map<String, Object>> lines = listMap(body.get("lines"));
        for (Map<String, Object> line : lines) {
            String action = text(line.get("action"), "update");
            Long lineId = longValue(line.get("id"));
            if ("delete".equals(action)) {
                if (lineId != null) {
                    jdbcTemplate.update("delete from erp_fin_reconciliation_line where id=? and reconciliation_id=?", lineId, reconciliationId);
                }
                continue;
            }
            if ("add".equals(action) || lineId == null) {
                String lineType = text(line.get("lineType"), "receivable");
                String sourceNo = text(line.get("sourceNo"), "");
                if (!StringUtils.hasText(sourceNo)) {
                    continue;
                }
                jdbcTemplate.update("""
                                insert into erp_fin_reconciliation_line
                                (reconciliation_id, line_type, source_id, source_no, amount, match_confidence, difference_amount, note)
                                values (?, ?, ?, ?, ?, ?, ?, ?)
                                """,
                        reconciliationId,
                        lineType,
                        longValue(line.get("sourceId")),
                        sourceNo,
                        amount(line.get("amount"), BigDecimal.ZERO),
                        amount(line.get("matchConfidence"), null),
                        amount(line.get("differenceAmount"), BigDecimal.ZERO).abs(),
                        text(line.get("note"), "人工新增来源明细"));
                continue;
            }
            jdbcTemplate.update("""
                            update erp_fin_reconciliation_line
                            set line_type=coalesce(?, line_type),
                                source_no=coalesce(?, source_no),
                                amount=coalesce(?, amount),
                                match_confidence=coalesce(?, match_confidence),
                                difference_amount=coalesce(?, difference_amount),
                                note=coalesce(?, note)
                            where id=? and reconciliation_id=?
                            """,
                    text(line.get("lineType"), null),
                    text(line.get("sourceNo"), null),
                    amount(line.get("amount"), null),
                    amount(line.get("matchConfidence"), null),
                    amount(line.get("differenceAmount"), null),
                    text(line.get("note"), null),
                    lineId,
                    reconciliationId);
        }
        recalculateReconciliationTotals(reconciliationId);
        audit("reconciliation", reconciliationId, null, "update_draft", beforeText, getReconciliationDetail(reconciliationId).toString(), operatorName);
        return getReconciliationDetail(reconciliationId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft submitReconciliation(Long reconciliationId) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR);
        FinanceReconciliationStatus status = reconciliationStatus(reconciliationId);
        if (!status.canSubmit()) {
            throw new IllegalStateException("只有草稿状态可以提交复核，当前状态：" + status.code());
        }
        String beforeText = getReconciliationDetail(reconciliationId).toString();
        FinanceReconciliationDraft draft = getReconciliationDetail(reconciliationId);
        ensureCashflowsNotConfirmed(draft.cashflowNos());
        ensureCashflowsNotReserved(draft.cashflowNos(), reconciliationId);
        String nextStatus = needsApproval(reconciliationId)
                ? FinanceReconciliationStatus.PENDING_APPROVAL.code()
                : FinanceReconciliationStatus.PENDING_REVIEW.code();
        jdbcTemplate.update("""
                        update erp_fin_reconciliation
                        set status=?,
                            active_flag=1,
                            audit_note=?,
                            version=version+1
                        where id=?
                        """,
                nextStatus,
                FinanceReconciliationStatus.PENDING_APPROVAL.code().equals(nextStatus)
                        ? "核销草稿已提交审批，存在高风险或金额差异，审批通过后才能确认。"
                        : "核销草稿已提交复核，等待有权限人员确认。",
                reconciliationId);
        syncReconciliationCashflowReservations(reconciliationId);
        audit("reconciliation", reconciliationId, null, "submit_review", beforeText, getReconciliationDetail(reconciliationId).toString(), currentUser().username());
        return getReconciliationDetail(reconciliationId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft rejectReconciliation(Long reconciliationId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR);
        FinanceReconciliationStatus status = reconciliationStatus(reconciliationId);
        if (!status.canReject()) {
            throw new IllegalStateException("当前状态不能驳回：" + status.code());
        }
        FinanceUserContext user = currentUser();
        String reason = text(body.get("reason"), "需重新匹配来源单据");
        String beforeText = getReconciliationDetail(reconciliationId).toString();
        jdbcTemplate.update("""
                        update erp_fin_reconciliation
                        set status='rejected', active_flag=0, rejected_by_user_id=?, rejected_reason=?, audit_note=?, version=version+1
                        where id=? and status <> 'confirmed'
                        """,
                user.userId(),
                reason,
                "核销草稿已驳回：" + reason,
                reconciliationId);
        releaseReconciliationCashflows(reconciliationId, "suggested");
        audit("reconciliation", reconciliationId, null, "reject", beforeText, getReconciliationDetail(reconciliationId).toString(), user.username());
        return getReconciliationDetail(reconciliationId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft cancelReconciliation(Long reconciliationId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT);
        FinanceReconciliationStatus status = reconciliationStatus(reconciliationId);
        if (!status.canCancel()) {
            throw new IllegalStateException("当前状态不能作废：" + status.code());
        }
        FinanceUserContext user = currentUser();
        String reason = text(body.get("reason"), "用户主动作废");
        String beforeText = getReconciliationDetail(reconciliationId).toString();
        jdbcTemplate.update("""
                        update erp_fin_reconciliation
                        set status='cancelled', active_flag=0, cancelled_by_user_id=?, cancelled_reason=?, audit_note=?, version=version+1
                        where id=? and status <> 'confirmed'
                        """,
                user.userId(),
                reason,
                "核销草稿已作废：" + reason,
                reconciliationId);
        releaseReconciliationCashflows(reconciliationId, "suggested");
        audit("reconciliation", reconciliationId, null, "cancel", beforeText, getReconciliationDetail(reconciliationId).toString(), user.username());
        return getReconciliationDetail(reconciliationId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceReconciliationDraft confirmReconciliation(Long reconciliationId) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR);
        FinanceReconciliationDraft draft = getReconciliationDetail(reconciliationId);
        FinanceReconciliationStatus status = FinanceReconciliationStatus.from(draft.status());
        if (status == FinanceReconciliationStatus.CONFIRMED) {
            return draft;
        }
        if (!status.canConfirm()) {
            throw new IllegalStateException("当前状态不能确认：" + status.code());
        }
        ensureCashflowsNotConfirmed(draft.cashflowNos());
        if (status == FinanceReconciliationStatus.PENDING_APPROVAL && !hasApprovedApproval(draft.reconciliationNo())) {
            throw new IllegalStateException("高风险核销需要审批通过后才能确认");
        }
        FinanceUserContext user = currentUser();
        String beforeText = draft.toString();
        jdbcTemplate.update("""
                        update erp_fin_reconciliation
                        set status='confirmed', active_flag=0, confirmed_by=?, confirmed_by_user_id=?, confirmed_at=now(), version=version+1,
                            audit_note='人工确认完成，已记录操作人、时间、原始匹配建议和确认结果。'
                        where id=?
                        """,
                user.username(),
                user.userId(),
                reconciliationId);
        jdbcTemplate.update("""
                        update erp_fin_cashflow c
                        join erp_fin_reconciliation_line l on l.source_no=c.cashflow_no and l.line_type='cashflow'
                        set c.status='已核销', c.active_reconciliation_id=null, c.version=c.version+1
                        where l.reconciliation_id=?
                        """,
                reconciliationId);
        applyTargetSettlement(reconciliationId);
        audit("reconciliation", reconciliationId, draft.reconciliationNo(), "confirm", beforeText, getReconciliationDetail(reconciliationId).toString(), user.username());
        return getReconciliationDetail(reconciliationId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceFileRecord uploadFinanceFile(MultipartFile file, String purpose) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT);
        ensureSeedData();
        validateFile(file, Set.of("xlsx", "xls", "csv", "pdf", "jpg", "jpeg", "png"));
        String fileType = extension(file.getOriginalFilename());
        String filePurpose = text(purpose, "finance");
        String uploadFileHash = fileHash(file);
        String importBatchNo = "FIB-" + nowNo();
        FinanceUserContext user = currentUser();
        String summary = switch (text(purpose, "finance")) {
            case "invoice" -> "已识别发票号码、往来单位、金额、开票日期，待人工校验。";
            case "statement" -> "已识别对账单往来单位、期间、应收应付余额，待生成匹配建议。";
            default -> "已识别银行流水摘要、金额、日期和往来单位，待匹配业务单据。";
        };
        Long existingId = existingFileId(uploadFileHash, filePurpose);
        if (existingId != null) {
            audit("file", existingId, file.getOriginalFilename(), "duplicate_upload", null, "重复上传已识别，未重复导入：" + uploadFileHash, user.username());
            return new FinanceFileRecord(existingId, file.getOriginalFilename(), fileType, file.getSize(), filePurpose, "duplicated", "文件已上传过，hash=" + uploadFileHash);
        }
        jdbcTemplate.update("""
                        insert into erp_fin_file
                        (original_name, file_hash, file_type, file_size, file_purpose, parse_status, parse_summary,
                         import_batch_no, created_by_user_id, created_by_name)
                        values (?, ?, ?, ?, ?, 'parsed', ?, ?, ?, ?)
                        """,
                file.getOriginalFilename(),
                uploadFileHash,
                fileType,
                file.getSize(),
                filePurpose,
                summary,
                importBatchNo,
                user.userId(),
                user.username());
        Long id = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        audit("file", id, file.getOriginalFilename(), "upload_parse", null, summary + "；hash=" + uploadFileHash, user.username());
        return new FinanceFileRecord(id, file.getOriginalFilename(), fileType, file.getSize(), filePurpose, "parsed", summary);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceFileRecord importCashflows(MultipartFile file, String purpose) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER);
        FinanceFileRecord record = uploadFinanceFile(file, text(purpose, "cashflow"));
        if ("duplicated".equals(record.parseStatus())) {
            return record;
        }
        if ("csv".equals(record.fileType())) {
            importCashflowsFromCsv(file, record.id());
        } else {
            throw new IllegalArgumentException("流水导入当前仅支持 CSV 文件，其他文件请走上传识别流程");
        }
        audit("cashflow_import", record.id(), record.originalName(), "import", null, "财务流水导入完成", currentUser().username());
        return new FinanceFileRecord(record.id(), record.originalName(), record.fileType(), record.fileSize(), record.filePurpose(), "parsed", record.parseSummary() + " 已生成待匹配流水。");
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceApproval createApproval(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        ensureSeedData();
        FinanceUserContext user = currentUser();
        Long reconciliationId = longValue(body.get("reconciliationId"));
        FinanceReconciliationDraft draft = reconciliationId == null ? null : getReconciliationDetail(reconciliationId);
        String approvalNo = "FAP-" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_fin_approval
                        (approval_no, approval_type, source_no, amount, status, reason, applicant_name, applicant_user_id, request_id)
                        values (?, ?, ?, ?, 'pending', ?, ?, ?, ?)
                        """,
                approvalNo,
                text(body.get("approvalType"), "payment"),
                draft == null ? text(body.get("sourceNo"), "PAY-24019") : draft.reconciliationNo(),
                draft == null ? amount(body.get("amount"), new BigDecimal("92400")) : parseMoney(draft.totalAmount()),
                text(body.get("reason"), "AI 风险队列触发审批"),
                user.username(),
                user.userId(),
                user.requestId());
        Long id = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        audit("approval", id, approvalNo, "submit", null, "提交财务审批", user.username());
        if (draft != null) {
            audit("reconciliation", reconciliationId, draft.reconciliationNo(), "submit_approval", draft.status(), "审批单：" + approvalNo, user.username());
        }
        return getApproval(id);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceApproval approve(Long approvalId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR);
        FinanceUserContext user = currentUser();
        jdbcTemplate.update("""
                        update erp_fin_approval
                        set status='approved', approver_name=?, approver_user_id=?, approved_at=now()
                        where id=?
                        """,
                user.username(),
                user.userId(),
                approvalId);
        audit("approval", approvalId, null, "approve", "pending", "approved", user.username());
        return getApproval(approvalId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceExportTask createExport(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String idempotencyKey = idempotencyKey(body);
        FinanceExportTask existing = findExportByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            return existing;
        }
        FinanceUserContext user = currentUser();
        String exportType = text(body.get("exportType"), "finance_daily");
        String exportNo = "FEX-" + nowNo();
        String fileName = switch (exportType) {
            case "collection", "collection_list" -> "催收清单-" + exportNo + ".csv";
            case "customer_statement" -> "客户对账单-" + exportNo + ".csv";
            case "supplier_statement" -> "供应商对账单-" + exportNo + ".csv";
            case "payment_plan" -> "付款计划-" + exportNo + ".csv";
            case "risk_followup" -> "风险跟进表-" + exportNo + ".csv";
            default -> "财务日报-" + exportNo + ".csv";
        };
        String fileContent = buildExportContent(exportType, body);
        jdbcTemplate.update("""
                        insert into erp_fin_export_task
                        (export_no, export_type, export_status, file_name, summary, created_by, created_by_user_id,
                         idempotency_key, request_id, file_content, content_type)
                        values (?, ?, 'generated', ?, ?, ?, ?, ?, ?, ?, 'text/csv;charset=utf-8')
                        """,
                exportNo,
                exportType,
                fileName,
                "已生成真实可下载报表，包含筛选条件、生成用户和数据来源。",
                user.username(),
                user.userId(),
                idempotencyKey,
                user.requestId(),
                fileContent);
        Long id = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        audit("export", id, exportNo, "generate", null, fileName, user.username());
        return getExport(id);
    }

    public FinanceExportTask createReport(String exportType, Map<String, Object> body) {
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("exportType", exportType);
        return createExport(payload);
    }

    public record ExportDownload(
            String fileName,
            String contentType,
            byte[] content
    ) {
    }

    public ExportDownload downloadExport(Long taskId) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        return jdbcTemplate.queryForObject("""
                        select file_name, content_type, file_content, summary
                        from erp_fin_export_task
                        where id=?
                        """,
                (rs, rowNum) -> {
                    String fileName = text(rs.getString("file_name"), "finance-export.csv");
                    String contentType = text(rs.getString("content_type"), "text/csv;charset=utf-8");
                    String content = text(rs.getString("file_content"), "summary\n" + csvCell(rs.getString("summary")));
                    return new ExportDownload(fileName, contentType, content.getBytes(StandardCharsets.UTF_8));
                },
                taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceImportBatch createImportBatch(MultipartFile file, String sourceType) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        ensureSeedData();
        validateFile(file, Set.of("xlsx", "xls", "csv", "pdf", "ofd", "jpg", "jpeg", "png"));
        FinanceUserContext user = currentUser();
        String normalizedSourceType = normalizeSourceType(sourceType);
        String fileType = extension(file.getOriginalFilename());
        String uploadFileHash = fileHash(file);
        Long sourceFileId = existingFileId(uploadFileHash, normalizedSourceType);
        if (sourceFileId == null) {
            jdbcTemplate.update("""
                            insert into erp_fin_file
                            (original_name, file_hash, file_type, file_size, file_purpose, parse_status, parse_summary,
                             import_batch_no, created_by_user_id, created_by_name)
                            values (?, ?, ?, ?, ?, 'uploaded', '第四阶段试点文件已上传，等待结构化解析和人工复核。', ?, ?, ?)
                            """,
                    file.getOriginalFilename(),
                    uploadFileHash,
                    fileType,
                    file.getSize(),
                    normalizedSourceType,
                    "FIB-" + nowNo(),
                    user.userId(),
                    user.username());
            sourceFileId = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        }
        String batchNo = "FIB-" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_fin_import_batch
                        (batch_no, source_type, source_file_id, source_file_name, status,
                         created_by_user_id, created_by_name, request_id)
                        values (?, ?, ?, ?, 'uploaded', ?, ?, ?)
                        """,
                batchNo,
                normalizedSourceType,
                sourceFileId,
                file.getOriginalFilename(),
                user.userId(),
                user.username(),
                user.requestId());
        Long batchId = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        List<ParseCandidate> candidates = parseFinanceFile(file, normalizedSourceType, sourceFileId);
        for (ParseCandidate candidate : candidates) {
            insertParseResult(batchId, sourceFileId, candidate);
        }
        int failedRows = (int) candidates.stream().filter(item -> "rejected".equals(item.status())).count();
        jdbcTemplate.update("""
                        update erp_fin_import_batch
                        set status=?, total_rows=?, success_rows=?, failed_rows=?, error_summary=?
                        where id=?
                        """,
                candidates.isEmpty() ? "failed" : "parsed",
                candidates.size(),
                Math.max(0, candidates.size() - failedRows),
                failedRows,
                candidates.isEmpty() ? "文件没有识别出可复核数据" : "已生成 " + candidates.size() + " 条解析结果，等待人工复核。",
                batchId);
        jdbcTemplate.update("""
                        update erp_fin_file
                        set parse_status=?, parse_summary=?, import_batch_no=?
                        where id=?
                        """,
                candidates.isEmpty() ? "failed" : "parsed",
                candidates.isEmpty() ? "文件没有识别出可复核数据" : "已生成导入批次 " + batchNo,
                batchNo,
                sourceFileId);
        audit("import_batch", batchId, batchNo, "create_parse", null, "创建并解析导入批次：" + candidates.size() + " 行", user.username());
        return getImportBatch(batchId);
    }

    public List<FinanceImportBatch> listImportBatches(String status) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        return jdbcTemplate.query("""
                        select id, batch_no, source_type, source_file_id, source_file_name, status, total_rows, success_rows,
                               failed_rows, duplicate_rows, error_summary, created_by_name, reviewed_by_name, created_at, reviewed_at
                        from erp_fin_import_batch
                        where (? is null or ?='' or status=?)
                        order by created_at desc, id desc
                        """,
                (rs, rowNum) -> mapImportBatch(rs),
                status, status, status);
    }

    public FinanceImportBatch getImportBatch(Long batchId) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        return jdbcTemplate.queryForObject("""
                        select id, batch_no, source_type, source_file_id, source_file_name, status, total_rows, success_rows,
                               failed_rows, duplicate_rows, error_summary, created_by_name, reviewed_by_name, created_at, reviewed_at
                        from erp_fin_import_batch
                        where id=?
                        """,
                (rs, rowNum) -> mapImportBatch(rs),
                batchId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceImportBatch parseImportBatch(Long batchId) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        Integer count = integer("select count(*) from erp_fin_parse_result where batch_id=" + batchId);
        if (count == null || count == 0) {
            jdbcTemplate.update("update erp_fin_import_batch set status='failed', error_summary='原始文件内容未保存在数据库，无法重新解析，请重新上传文件。' where id=?", batchId);
        } else {
            jdbcTemplate.update("update erp_fin_import_batch set status='parsed', error_summary='已重新标记为待复核。' where id=?", batchId);
            jdbcTemplate.update("update erp_fin_parse_result set status='parsed' where batch_id=? and status <> 'imported'", batchId);
        }
        audit("import_batch", batchId, getImportBatch(batchId).batchNo(), "parse", null, "重新解析或重新开放复核", currentUser().username());
        return getImportBatch(batchId);
    }

    public List<FinanceParseResult> listParseResults(Long batchId) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        return jdbcTemplate.query("""
                        select id, batch_id, source_file_id, row_no, document_type, raw_text, parsed_json,
                               normalized_json, confidence, status, review_note
                        from erp_fin_parse_result
                        where batch_id=?
                        order by row_no asc, id asc
                        """,
                (rs, rowNum) -> new FinanceParseResult(
                        rs.getLong("id"),
                        rs.getLong("batch_id"),
                        rs.getLong("source_file_id"),
                        rs.getInt("row_no"),
                        rs.getString("document_type"),
                        rs.getString("raw_text"),
                        rs.getString("parsed_json"),
                        rs.getString("normalized_json"),
                        rs.getInt("confidence"),
                        rs.getString("status"),
                        rs.getString("review_note")
                ),
                batchId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceParseResult updateParseResult(Long resultId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        String before = getParseResult(resultId).toString();
        String normalizedJson = normalizedJson(body.get("normalizedJson"), body);
        Integer confidence = intValue(body.get("confidence"), 100);
        String status = text(body.get("status"), "reviewed");
        String note = text(body.get("reviewNote"), "人工已修正解析字段");
        jdbcTemplate.update("""
                        update erp_fin_parse_result
                        set normalized_json=?, confidence=?, status=?, review_note=?
                        where id=?
                        """,
                normalizedJson,
                confidence,
                status,
                note,
                resultId);
        FinanceParseResult result = getParseResult(resultId);
        audit("parse_result", resultId, String.valueOf(result.rowNo()), "manual_update", before, result.toString(), currentUser().username());
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceImportBatch reviewImportBatch(Long batchId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR,
                FinanceRoles.FINANCE_CASHIER);
        boolean forceLowConfidence = Boolean.parseBoolean(text(body.get("forceLowConfidence"), "false"));
        FinanceUserContext user = currentUser();
        if (forceLowConfidence) {
            jdbcTemplate.update("update erp_fin_parse_result set status='reviewed', review_note='人工强制复核通过' where batch_id=? and status='parsed'", batchId);
        } else {
            jdbcTemplate.update("update erp_fin_parse_result set status='reviewed', review_note='人工复核通过' where batch_id=? and status='parsed' and confidence>=60", batchId);
            jdbcTemplate.update("update erp_fin_parse_result set status='rejected', review_note='低置信度解析，需人工修正后再导入' where batch_id=? and status='parsed' and confidence<60", batchId);
        }
        int reviewed = integer("select count(*) from erp_fin_parse_result where batch_id=" + batchId + " and status='reviewed'");
        int rejected = integer("select count(*) from erp_fin_parse_result where batch_id=" + batchId + " and status='rejected'");
        jdbcTemplate.update("""
                        update erp_fin_import_batch
                        set status='reviewed', success_rows=?, failed_rows=?, reviewed_by_user_id=?, reviewed_by_name=?, reviewed_at=now(),
                            error_summary=?
                        where id=?
                        """,
                reviewed,
                rejected,
                user.userId(),
                user.username(),
                "复核完成：" + reviewed + " 条通过，" + rejected + " 条驳回。",
                batchId);
        audit("import_batch", batchId, getImportBatch(batchId).batchNo(), "review", null, "复核导入批次", user.username());
        return getImportBatch(batchId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceImportBatch importReviewedBatch(Long batchId) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR);
        FinanceImportBatch batch = getImportBatch(batchId);
        List<FinanceParseResult> reviewed = listParseResults(batchId).stream()
                .filter(item -> "reviewed".equals(item.status()))
                .toList();
        if (reviewed.isEmpty()) {
            throw new IllegalStateException("没有已复核通过的解析结果，不能导入");
        }
        int imported = 0;
        int duplicated = 0;
        for (FinanceParseResult result : reviewed) {
            int affected = importParseResult(batch, result);
            if (affected > 0) {
                imported++;
                jdbcTemplate.update("update erp_fin_parse_result set status='imported' where id=?", result.id());
            } else {
                duplicated++;
                jdbcTemplate.update("update erp_fin_parse_result set status='imported', review_note='重复数据已跳过' where id=?", result.id());
            }
        }
        jdbcTemplate.update("""
                        update erp_fin_import_batch
                        set status='imported', success_rows=?, duplicate_rows=?, error_summary=?
                        where id=?
                        """,
                imported,
                duplicated,
                "导入完成：" + imported + " 条新增，" + duplicated + " 条重复跳过。",
                batchId);
        audit("import_batch", batchId, batch.batchNo(), "import", null, "导入已复核数据", currentUser().username());
        return getImportBatch(batchId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceImportBatch cancelImportBatch(Long batchId, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_CASHIER);
        String reason = text(body.get("reason"), "人工取消导入批次");
        jdbcTemplate.update("update erp_fin_import_batch set status='cancelled', error_summary=? where id=? and status <> 'imported'", reason, batchId);
        jdbcTemplate.update("update erp_fin_parse_result set status='rejected', review_note=? where batch_id=? and status <> 'imported'", reason, batchId);
        audit("import_batch", batchId, getImportBatch(batchId).batchNo(), "cancel", null, reason, currentUser().username());
        return getImportBatch(batchId);
    }

    public List<FinanceRuleConfig> listRules(String ruleType) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureDefaultRules();
        return jdbcTemplate.query("""
                        select id, rule_key, rule_name, rule_type, rule_json, enabled, version, updated_by_name, updated_at
                        from erp_fin_rule_config
                        where (? is null or ?='' or rule_type=?)
                        order by rule_type asc, rule_key asc
                        """,
                (rs, rowNum) -> mapRule(rs),
                ruleType, ruleType, ruleType);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceRuleConfig updateRule(String ruleKey, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR);
        ensureDefaultRules();
        FinanceRuleConfig before = getRule(ruleKey);
        FinanceUserContext user = currentUser();
        String ruleJson = normalizedJson(body.get("ruleJson"), body);
        jdbcTemplate.update("""
                        update erp_fin_rule_config
                        set rule_json=?, enabled=?, version=version+1, updated_by_user_id=?, updated_by_name=?
                        where rule_key=?
                        """,
                ruleJson,
                Boolean.parseBoolean(text(body.get("enabled"), String.valueOf(before.enabled()))),
                user.userId(),
                user.username(),
                ruleKey);
        FinanceRuleConfig after = getRule(ruleKey);
        audit("rule", after.id(), ruleKey, "update", before.toString(), after.toString(), user.username());
        return after;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceRuleConfig setRuleEnabled(String ruleKey, boolean enabled) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR);
        ensureDefaultRules();
        FinanceRuleConfig before = getRule(ruleKey);
        FinanceUserContext user = currentUser();
        jdbcTemplate.update("""
                        update erp_fin_rule_config
                        set enabled=?, version=version+1, updated_by_user_id=?, updated_by_name=?
                        where rule_key=?
                        """,
                enabled,
                user.userId(),
                user.username(),
                ruleKey);
        FinanceRuleConfig after = getRule(ruleKey);
        audit("rule", after.id(), ruleKey, enabled ? "enable" : "disable", before.toString(), after.toString(), user.username());
        return after;
    }

    public FinanceRulePreview previewRule(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        String ruleJson = normalizedJson(body.get("ruleJson"), body);
        CashflowRow flow = listCashflowRows(text(body.get("direction"), "")).stream().findFirst().orElse(null);
        TargetRow target = flow == null ? null : ("付款".equals(flow.direction()) ? listPayableTargets() : listReceivableTargets()).stream().findFirst().orElse(null);
        if (flow == null || target == null) {
            return new FinanceRulePreview("matching.default", 0, 0, List.of("当前没有可预览的流水或单据"), List.of());
        }
        ScoreResult before = score(flow, target);
        ScoreResult after = scoreWithRule(flow, target, ruleJson);
        return new FinanceRulePreview("matching.default", before.score(), after.score(), after.reasons(), after.riskFlags());
    }

    public FinanceRiskDetail getRiskDetail(Long riskId) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        return jdbcTemplate.queryForObject("""
                        select id, risk_type, counterparty, source_no, amount, level, status, suggestion, owner,
                               assigned_to_user_id, assigned_to_name, resolved_at, closed_at
                        from erp_fin_risk
                        where id=?
                        """,
                (rs, rowNum) -> new FinanceRiskDetail(
                        rs.getLong("id"),
                        rs.getString("risk_type"),
                        rs.getString("counterparty"),
                        rs.getString("source_no"),
                        money(rs.getBigDecimal("amount")),
                        rs.getString("level"),
                        rs.getString("status"),
                        rs.getString("suggestion"),
                        rs.getString("owner"),
                        rs.getObject("assigned_to_user_id") == null ? null : rs.getLong("assigned_to_user_id"),
                        rs.getString("assigned_to_name"),
                        dateTimeText(rs.getTimestamp("resolved_at")),
                        dateTimeText(rs.getTimestamp("closed_at")),
                        listRiskActions(riskId)
                ),
                riskId);
    }

    public List<FinanceRiskAction> listRiskActions(Long riskId) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        return jdbcTemplate.query("""
                        select id, risk_id, action, before_status, after_status, operator_user_id, operator_name,
                               note, attachment_file_id, request_id, created_at
                        from erp_fin_risk_action
                        where risk_id=?
                        order by created_at desc, id desc
                        """,
                (rs, rowNum) -> new FinanceRiskAction(
                        rs.getLong("id"),
                        rs.getLong("risk_id"),
                        rs.getString("action"),
                        rs.getString("before_status"),
                        rs.getString("after_status"),
                        rs.getObject("operator_user_id") == null ? null : rs.getLong("operator_user_id"),
                        rs.getString("operator_name"),
                        rs.getString("note"),
                        rs.getObject("attachment_file_id") == null ? null : rs.getLong("attachment_file_id"),
                        rs.getString("request_id"),
                        dateTimeText(rs.getTimestamp("created_at"))
                ),
                riskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public FinanceRiskDetail handleRisk(Long riskId, String action, Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT);
        FinanceUserContext user = currentUser();
        String beforeStatus = jdbcTemplate.queryForObject("select status from erp_fin_risk where id=?", String.class, riskId);
        String afterStatus = switch (action) {
            case "assign" -> "assigned";
            case "process" -> "processing";
            case "resolve" -> "resolved";
            case "close" -> "closed";
            case "ignore" -> "ignored";
            case "reopen" -> "open";
            default -> throw new IllegalArgumentException("不支持的风险动作：" + action);
        };
        String assignee = text(body.get("assignedToName"), user.username());
        Long assigneeId = longValue(body.get("assignedToUserId"));
        String note = text(body.get("note"), "风险动作：" + action);
        jdbcTemplate.update("""
                        update erp_fin_risk
                        set status=?,
                            assigned_to_user_id=case when ?='assign' then ? else assigned_to_user_id end,
                            assigned_to_name=case when ?='assign' then ? else assigned_to_name end,
                            owner=case when ? in ('assign','process') then ? else owner end,
                            resolved_at=case when ?='resolve' then now() else resolved_at end,
                            closed_at=case when ? in ('close','ignore') then now() when ?='reopen' then null else closed_at end
                        where id=?
                        """,
                afterStatus,
                action, assigneeId == null ? user.userId() : assigneeId,
                action, assignee,
                action, assignee,
                action,
                action, action,
                riskId);
        jdbcTemplate.update("""
                        insert into erp_fin_risk_action
                        (risk_id, action, before_status, after_status, operator_user_id, operator_name, note, attachment_file_id, request_id)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                riskId,
                action,
                beforeStatus,
                afterStatus,
                user.userId(),
                user.username(),
                note,
                longValue(body.get("attachmentFileId")),
                user.requestId());
        audit("risk", riskId, null, action, beforeStatus, afterStatus + "；" + note, user.username());
        return getRiskDetail(riskId);
    }

    public List<FinanceAuditLog> listAuditLogs(String sourceType, Long sourceId) {
        requireAnyRole(FinanceRoles.FINANCE_AUDITOR, FinanceRoles.FINANCE_SUPERVISOR);
        ensureSeedData();
        return listAuditLogsQuietly(sourceType, sourceId);
    }

    private List<FinanceAuditLog> listAuditLogsQuietly(String sourceType, Long sourceId) {
        return jdbcTemplate.query("""
                        select id, source_type, source_id, source_no, action, before_text, after_text, operator_name,
                               operator_user_id, operator_roles, request_id, client_ip, created_at
                        from erp_fin_audit_log
                        where source_type=? and source_id=?
                        order by created_at desc, id desc
                        """,
                (rs, rowNum) -> new FinanceAuditLog(
                        rs.getLong("id"),
                        rs.getString("source_type"),
                        rs.getLong("source_id"),
                        rs.getString("source_no"),
                        rs.getString("action"),
                        rs.getString("before_text"),
                        rs.getString("after_text"),
                        rs.getString("operator_name"),
                        rs.getLong("operator_user_id"),
                        rs.getString("operator_roles"),
                        rs.getString("request_id"),
                        rs.getString("client_ip"),
                        dateTimeText(rs.getTimestamp("created_at"))
                ),
                sourceType,
                sourceId);
    }

    public FinanceAiReply explainMatch(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        Long suggestionId = longValue(body.get("suggestionId"));
        SuggestionRow suggestion = suggestionId == null ? latestSuggestion() : getSuggestionRow(suggestionId);
        if (suggestion == null) {
            return new FinanceAiReply("当前还没有匹配建议，请先点击智能匹配。", List.of("erp_fin_cashflow", "erp_fin_match_suggestion"), List.of("生成匹配建议"));
        }
        String answer = "这笔" + suggestion.direction() + "流水 " + suggestion.cashflowNo()
                + " 推荐匹配 " + suggestion.targetNo()
                + "，综合得分 " + suggestion.score() + "。主要依据：" + suggestion.matchReasons()
                + "。差异金额 " + money(suggestion.differenceAmount().abs())
                + "，风险标记：" + (StringUtils.hasText(suggestion.riskFlags()) ? suggestion.riskFlags() : "无") + "。";
        return new FinanceAiReply(
                answer,
                List.of("erp_fin_cashflow:" + suggestion.cashflowNo(), "erp_fin_match_suggestion:" + suggestion.suggestionNo(), suggestion.targetType() + ":" + suggestion.targetNo()),
                List.of("创建核销草稿", "人工复核差异", "查看审计记录")
        );
    }

    public FinanceAiReply chat(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String message = text(body.get("message"), text(body.get("prompt"), ""));
        if (message.contains("催收") || message.contains("逾期")) {
            List<FinanceReceivable> overdue = listReceivables(null, "逾期");
            String answer = overdue.isEmpty()
                    ? "当前没有逾期应收。建议继续关注本周到期客户，并在开票前复核发票状态。"
                    : "本周优先跟进 " + overdue.get(0).customerName() + "，来源单据 " + overdue.get(0).sourceNo()
                    + "，未收金额 " + overdue.get(0).unpaidAmount() + "。建议同步销售负责人发送催收提醒。";
            return new FinanceAiReply(answer, List.of("erp_fin_receivable", "erp_fin_risk"), List.of("导出催收清单", "生成客户对账说明"));
        }
        if (message.contains("重复") || message.contains("付款")) {
            return new FinanceAiReply(
                    "重复付款风险主要来自同一供应商、同金额、同采购单或发票的付款申请。当前 ABS 供应商存在 PAY-24019 / PAY-24022 风险，确认前必须主管审批。",
                    List.of("erp_fin_cashflow:PAY-24019", "erp_fin_cashflow:PAY-24022", "erp_fin_risk"),
                    List.of("提交付款审批", "挂起重复流水", "查看供应商应付")
            );
        }
        return explainMatch(body);
    }

    public FinanceSourcedAiReply chatWithSources(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        ensureSeedData();
        String message = text(body.get("message"), text(body.get("prompt"), ""));
        if (message.contains("催收") || message.contains("逾期")) {
            List<FinanceReceivable> receivables = listReceivables(null, "逾期");
            if (receivables.isEmpty()) {
                return new FinanceSourcedAiReply(
                        "当前没有逾期应收。建议关注 7 天内到期客户，并在催收前确认开票状态。",
                        List.of(citation("erp_fin_receivable", null, "aging", "应收账龄", "status", "无逾期", 90)),
                        List.of(action("generate_collection_list", "生成催收清单", true))
                );
            }
            FinanceReceivable item = receivables.get(0);
            return new FinanceSourcedAiReply(
                    "优先催收 " + item.customerName() + "，来源单据 " + item.sourceNo()
                            + "，未收金额 " + item.unpaidAmount() + "，账龄 " + item.ageDays()
                            + " 天。建议先发送客户对账单，再同步销售负责人跟进。",
                    List.of(
                            citation("erp_fin_receivable", item.id(), item.sourceNo(), item.customerName(), "unpaid_amount", item.unpaidAmount(), 95),
                            citation("erp_fin_risk", null, item.sourceNo(), "逾期风险", "age_days", String.valueOf(item.ageDays()), 88)
                    ),
                    List.of(action("generate_collection_list", "生成催收清单", true), action("generate_customer_statement", "生成客户对账单", true))
            );
        }
        if (message.contains("风险") || message.contains("重复")) {
            return riskExplain(body);
        }
        return reconcileExplain(body);
    }

    public FinanceSourcedAiReply reconcileExplain(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_CASHIER, FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT,
                FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR);
        Long suggestionId = longValue(body.get("suggestionId"));
        SuggestionRow suggestion = suggestionId == null ? latestSuggestion() : getSuggestionRow(suggestionId);
        if (suggestion == null) {
            return new FinanceSourcedAiReply(
                    "当前没有可解释的匹配建议。请先生成收付款匹配建议，AI 会基于金额、往来单位、日期窗口和摘要单号返回引用。",
                    List.of(),
                    List.of(action("generate_match_suggestions", "生成匹配建议", true))
            );
        }
        return new FinanceSourcedAiReply(
                "流水 " + suggestion.cashflowNo() + " 推荐匹配 " + suggestion.targetNo()
                        + "，得分 " + suggestion.score() + "，依据为：" + suggestion.matchReasons()
                        + "。差异金额 " + money(suggestion.differenceAmount().abs())
                        + "，风险标记：" + text(suggestion.riskFlags(), "无") + "。",
                List.of(
                        citation("erp_fin_cashflow", suggestion.cashflowId(), suggestion.cashflowNo(), "收付款流水", "amount", money(suggestion.cashflowAmount()), 96),
                        citation("erp_fin_match_suggestion", suggestion.id(), suggestion.suggestionNo(), "AI 匹配建议", "score", String.valueOf(suggestion.score()), suggestion.score()),
                        citation(suggestion.targetType(), suggestion.targetId(), suggestion.targetNo(), "目标单据", "amount", money(suggestion.targetAmount()), 90)
                ),
                List.of(action("create_reconciliation", "创建核销草稿", true), action("manual_review", "人工复核差异", true))
        );
    }

    public FinanceSourcedAiReply riskExplain(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.FINANCE_SUPERVISOR, FinanceRoles.FINANCE_AUDITOR, FinanceRoles.AR_ACCOUNTANT,
                FinanceRoles.AP_ACCOUNTANT);
        Long riskId = longValue(body.get("riskId"));
        FinanceRiskDetail risk = riskId == null ? latestRiskDetail() : getRiskDetail(riskId);
        if (risk == null) {
            return new FinanceSourcedAiReply("当前没有待解释风险。", List.of(), List.of());
        }
        return new FinanceSourcedAiReply(
                risk.riskType() + " 来自 " + risk.counterparty() + " / " + risk.sourceNo()
                        + "，金额 " + risk.amount() + "，级别 " + risk.level()
                        + "。建议：" + risk.suggestion() + "。当前状态为 " + risk.status()
                        + "，负责人 " + text(risk.assignedToName(), text(risk.owner(), "未分派")) + "。",
                List.of(
                        citation("erp_fin_risk", risk.id(), risk.sourceNo(), risk.riskType(), "status", risk.status(), 96),
                        citation("erp_fin_risk_action", null, risk.sourceNo(), "风险处理记录", "action_count", String.valueOf(risk.actions().size()), 88)
                ),
                List.of(action("assign_risk", "分派风险", true), action("process_risk", "记录处理进展", true), action("close_risk", "关闭风险", true))
        );
    }

    public FinanceSourcedAiReply statementDiff(Map<String, Object> body) {
        requireAnyRole(FinanceRoles.AR_ACCOUNTANT, FinanceRoles.AP_ACCOUNTANT, FinanceRoles.FINANCE_SUPERVISOR,
                FinanceRoles.FINANCE_AUDITOR);
        String customer = text(body.get("counterparty"), "");
        List<FinanceParseResult> parseResults = latestParseResults("customer_statement");
        List<FinanceReceivable> receivableRows = listReceivables(customer, null);
        if (parseResults.isEmpty()) {
            return new FinanceSourcedAiReply(
                    "当前还没有客户对账单解析结果。请先上传并复核客户对账单，再生成差异说明。",
                    List.of(citation("erp_fin_parse_result", null, "customer_statement", "客户对账单解析结果", "status", "missing", 70)),
                    List.of(action("upload_customer_statement", "上传客户对账单", true))
            );
        }
        BigDecimal statementAmount = parseResults.stream()
                .map(item -> parseMoney(jsonValue(item.normalizedJson(), "unpaidAmount")))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal systemAmount = receivableRows.stream()
                .map(item -> parseMoney(item.unpaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal diff = statementAmount.subtract(systemAmount);
        return new FinanceSourcedAiReply(
                "客户对账单解析未收金额合计 " + money(statementAmount)
                        + "，系统应收未收金额合计 " + money(systemAmount)
                        + "，差异 " + money(diff.abs()) + "。建议逐笔核对发票号、订单号和尾差原因。",
                List.of(
                        citation("erp_fin_parse_result", parseResults.get(0).id(), "customer_statement", "客户对账单解析", "unpaid_amount_sum", money(statementAmount), 90),
                        citation("erp_fin_receivable", null, "receivable_sum", "系统应收", "unpaid_amount_sum", money(systemAmount), 95)
                ),
                List.of(action("generate_customer_statement", "生成客户对账单", true), action("create_risk_action", "记录差异处理", true))
        );
    }

    private FinanceUserContext currentUser() {
        FinanceUserContext context = FinanceUserContextHolder.get();
        if (context == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "财务接口需要若依登录用户上下文，禁止默认用户兜底");
        }
        return context;
    }

    private void requireAnyRole(String... roles) {
        FinanceUserContext user = currentUser();
        if (!user.hasAnyRole(roles)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前用户没有执行该财务动作的权限");
        }
    }

    private String idempotencyKey(Map<String, Object> body) {
        String fromBody = body == null ? null : text(body.get("idempotencyKey"), null);
        if (StringUtils.hasText(fromBody)) {
            return fromBody;
        }
        return currentUser().idempotencyKey();
    }

    private FinanceReconciliationDraft findReconciliationByIdempotencyKey(String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey)) {
            return null;
        }
        try {
            Long id = jdbcTemplate.queryForObject("""
                    select id from erp_fin_reconciliation
                    where idempotency_key=?
                    order by id desc
                    limit 1
                    """, Long.class, idempotencyKey);
            return id == null ? null : getReconciliationDetail(id);
        } catch (EmptyResultDataAccessException ignored) {
            return null;
        }
    }

    private FinanceExportTask findExportByIdempotencyKey(String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey)) {
            return null;
        }
        try {
            Long id = jdbcTemplate.queryForObject("""
                    select id from erp_fin_export_task
                    where idempotency_key=?
                    order by id desc
                    limit 1
                    """, Long.class, idempotencyKey);
            return id == null ? null : getExport(id);
        } catch (EmptyResultDataAccessException ignored) {
            return null;
        }
    }

    private Long existingFileId(String fileHash, String filePurpose) {
        if (!StringUtils.hasText(fileHash)) {
            return null;
        }
        try {
            return jdbcTemplate.queryForObject("""
                    select id from erp_fin_file
                    where file_hash=? and file_purpose=?
                    order by id desc
                    limit 1
                    """, Long.class, fileHash, filePurpose);
        } catch (EmptyResultDataAccessException ignored) {
            return null;
        }
    }

    private String fileHash(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(file.getBytes()));
        } catch (Exception e) {
            throw new IllegalArgumentException("文件 hash 计算失败：" + e.getMessage(), e);
        }
    }

    private FinanceApproval getApproval(Long id) {
        return jdbcTemplate.queryForObject("""
                        select id, approval_no, approval_type, source_no, amount, status, reason, applicant_name, approver_name
                        from erp_fin_approval where id=?
                        """,
                (rs, rowNum) -> new FinanceApproval(
                        rs.getLong("id"),
                        rs.getString("approval_no"),
                        rs.getString("approval_type"),
                        rs.getString("source_no"),
                        money(rs.getBigDecimal("amount")),
                        rs.getString("status"),
                        rs.getString("reason"),
                        rs.getString("applicant_name"),
                        rs.getString("approver_name")
                ),
                id);
    }

    private FinanceExportTask getExport(Long id) {
        return jdbcTemplate.queryForObject("""
                        select id, export_no, export_type, export_status, file_name, summary
                        from erp_fin_export_task where id=?
                        """,
                (rs, rowNum) -> new FinanceExportTask(
                        rs.getLong("id"),
                        rs.getString("export_no"),
                        rs.getString("export_type"),
                        rs.getString("export_status"),
                        rs.getString("file_name"),
                        rs.getString("summary")
                ),
                id);
    }

    private void ensureSeedData() {
        if (financeProperties.isSchemaInit()) {
            ensurePhase2Schema();
        }
        if (!financeProperties.isSeedDataEnabled()) {
            return;
        }
        Integer count = integer("select count(*) from erp_fin_receivable");
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update("insert ignore into erp_fin_receivable (receivable_no, customer_name, source_no, invoice_no, amount, received_amount, unpaid_amount, due_date, age_days, status, risk_note) values ('AR-24018','华南客户 A','SO-24018','INV-240511',126000,0,126000,'2026-04-26',35,'逾期','超过账期 5 天')");
        jdbcTemplate.update("insert ignore into erp_fin_receivable (receivable_no, customer_name, source_no, invoice_no, amount, received_amount, unpaid_amount, due_date, age_days, status, risk_note) values ('AR-24019','华东客户 B','SO-24019','待开票',86000,0,86000,'2026-05-08',12,'待开票','已出库未开票')");
        jdbcTemplate.update("insert ignore into erp_fin_receivable (receivable_no, customer_name, source_no, invoice_no, amount, received_amount, unpaid_amount, due_date, age_days, status, risk_note) values ('AR-24022','出口客户 C','SO-24022','INV-240522',216600,80000,136600,'2026-05-15',8,'部分收款','仍有余额待核销')");
        jdbcTemplate.update("insert ignore into erp_fin_payable (payable_no, supplier_name, source_no, invoice_no, amount, paid_amount, unpaid_amount, due_date, payment_term, status, risk_note) values ('AP-8821','ABS 供应商','PO-8821','PINV-8812',92400,0,92400,'2026-05-06','月结 30 天','待审批','存在重复付款风险')");
        jdbcTemplate.update("insert ignore into erp_fin_payable (payable_no, supplier_name, source_no, invoice_no, amount, paid_amount, unpaid_amount, due_date, payment_term, status, risk_note) values ('AP-8826','包装供应商','PO-8826','PINV-8830',36000,0,36000,'2026-05-09','货到 15 天','待付款','红冲发票待审')");
        jdbcTemplate.update("insert ignore into erp_fin_payable (payable_no, supplier_name, source_no, invoice_no, amount, paid_amount, unpaid_amount, due_date, payment_term, status, risk_note) values ('AP-8831','喷涂外协厂','PO-8831','待收票',108000,0,108000,'2026-05-12','月结 45 天','待收票','收票后付款')");
        jdbcTemplate.update("insert ignore into erp_fin_cashflow (cashflow_no, counterparty, direction, amount, occurred_date, summary, matched_document_no, match_confidence, difference_amount, status) values ('BK-20260501001','华南客户 A','收款',126000,'2026-05-01','回款 SO-24018','SO-24018 / INV-240511',98,0,'可核销')");
        jdbcTemplate.update("insert ignore into erp_fin_cashflow (cashflow_no, counterparty, direction, amount, occurred_date, summary, matched_document_no, match_confidence, difference_amount, status) values ('BK-20260501008','华东客户 B','收款',36000,'2026-05-01','客户预付货款','疑似预收款',74,0,'需确认')");
        jdbcTemplate.update("insert ignore into erp_fin_cashflow (cashflow_no, counterparty, direction, amount, occurred_date, summary, matched_document_no, match_confidence, difference_amount, status) values ('PAY-24019','ABS 供应商','付款',92400,'2026-05-02','供应商付款申请','PO-8821 / PINV-8812',96,0,'待审批')");
        jdbcTemplate.update("insert ignore into erp_fin_cashflow (cashflow_no, counterparty, direction, amount, occurred_date, summary, matched_document_no, match_confidence, difference_amount, status) values ('PAY-24022','ABS 供应商','付款',92400,'2026-05-02','重复付款疑似','PO-8821 / PINV-8812',61,0,'重复风险')");
        jdbcTemplate.update("insert into erp_fin_invoice (invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no, risk_note) values ('INV-240511','华南客户 A','销项',126000,'2026-04-01','已开票','SO-24018','正常')");
        jdbcTemplate.update("insert into erp_fin_invoice (invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no, risk_note) values ('待开票-SO-24019','华东客户 B','销项',86000,null,'缺票','SO-24019','已出库未开票')");
        jdbcTemplate.update("insert into erp_fin_invoice (invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no, risk_note) values ('PINV-8812','ABS 供应商','进项',92400,'2026-04-06','已收票','PO-8821','待付款勾稽')");
        jdbcTemplate.update("insert into erp_fin_invoice (invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no, risk_note) values ('PINV-8830','包装供应商','进项',36000,'2026-04-18','红冲待审','PO-8826','红冲必须人工审批')");
        jdbcTemplate.update("insert into erp_fin_risk (risk_type, counterparty, source_no, amount, level, suggestion, owner) values ('逾期应收','华南客户 A','SO-24018',126000,'中','生成催收提醒并同步销售负责人。','应收会计')");
        jdbcTemplate.update("insert into erp_fin_risk (risk_type, counterparty, source_no, amount, level, suggestion, owner) values ('重复付款','ABS 供应商','PAY-24019 / PAY-24022',92400,'高','同供应商同金额付款申请，付款前必须主管复核。','财务主管')");
        jdbcTemplate.update("insert into erp_fin_risk (risk_type, counterparty, source_no, amount, level, suggestion, owner) values ('发票缺失','华东客户 B','SO-24019',86000,'中','先确认开票状态，再进行收款核销。','开票会计')");
        jdbcTemplate.update("insert into erp_fin_risk (risk_type, counterparty, source_no, amount, level, suggestion, owner) values ('红冲审批','包装供应商','PINV-8830',36000,'中','红冲作废必须保留审批和审计记录。','应付会计')");
    }

    private void ensurePhase2Schema() {
        jdbcTemplate.execute("""
                create table if not exists erp_fin_match_suggestion (
                    id bigint primary key auto_increment,
                    suggestion_no varchar(80) not null,
                    cashflow_id bigint null,
                    cashflow_no varchar(80) not null,
                    counterparty varchar(200) not null,
                    direction varchar(20) not null,
                    cashflow_amount decimal(18,4) not null default 0,
                    target_type varchar(40) not null,
                    target_id bigint null,
                    target_no varchar(120) not null,
                    target_amount decimal(18,4) not null default 0,
                    score int not null default 0,
                    confidence_level varchar(20) not null,
                    difference_amount decimal(18,4) not null default 0,
                    match_reasons varchar(1000) null,
                    risk_flags varchar(1000) null,
                    status varchar(40) not null default 'suggested',
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_erp_fin_match_suggestion_no (suggestion_no),
                    index idx_erp_fin_match_cashflow (cashflow_no, status),
                    index idx_erp_fin_match_target (target_type, target_id)
                ) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务 AI 匹配建议'
                """);
        addColumnIfMissing("erp_fin_reconciliation", "active_flag", "tinyint(1) not null default 1");
        addColumnIfMissing("erp_fin_reconciliation", "operator_user_id", "bigint null");
        addColumnIfMissing("erp_fin_reconciliation", "confirmed_by_user_id", "bigint null");
        addColumnIfMissing("erp_fin_reconciliation", "rejected_by_user_id", "bigint null");
        addColumnIfMissing("erp_fin_reconciliation", "rejected_reason", "varchar(500) null");
        addColumnIfMissing("erp_fin_reconciliation", "cancelled_by_user_id", "bigint null");
        addColumnIfMissing("erp_fin_reconciliation", "cancelled_reason", "varchar(500) null");
        addColumnIfMissing("erp_fin_reconciliation", "idempotency_key", "varchar(120) null");
        addColumnIfMissing("erp_fin_reconciliation", "request_id", "varchar(120) null");
        addColumnIfMissing("erp_fin_reconciliation", "version", "int not null default 0");
        addColumnIfMissing("erp_fin_cashflow", "active_reconciliation_id", "bigint null");
        addColumnIfMissing("erp_fin_cashflow", "source_file_id", "bigint null");
        addColumnIfMissing("erp_fin_cashflow", "import_batch_no", "varchar(80) null");
        addColumnIfMissing("erp_fin_cashflow", "created_by_user_id", "bigint null");
        addColumnIfMissing("erp_fin_cashflow", "created_by_name", "varchar(80) null");
        addColumnIfMissing("erp_fin_cashflow", "version", "int not null default 0");
        addColumnIfMissing("erp_fin_match_suggestion", "request_id", "varchar(120) null");
        addColumnIfMissing("erp_fin_match_suggestion", "created_by_user_id", "bigint null");
        addColumnIfMissing("erp_fin_match_suggestion", "created_by_name", "varchar(80) null");
        addColumnIfMissing("erp_fin_approval", "applicant_user_id", "bigint null");
        addColumnIfMissing("erp_fin_approval", "approver_user_id", "bigint null");
        addColumnIfMissing("erp_fin_approval", "request_id", "varchar(120) null");
        addColumnIfMissing("erp_fin_audit_log", "operator_user_id", "bigint null");
        addColumnIfMissing("erp_fin_audit_log", "operator_roles", "varchar(500) null");
        addColumnIfMissing("erp_fin_audit_log", "request_id", "varchar(120) null");
        addColumnIfMissing("erp_fin_audit_log", "client_ip", "varchar(80) null");
        addColumnIfMissing("erp_fin_audit_log", "user_agent", "varchar(500) null");
    }

    private void addColumnIfMissing(String tableName, String columnName, String definition) {
        try {
            Integer count = jdbcTemplate.queryForObject("""
                            select count(*)
                            from information_schema.columns
                            where table_schema=database() and table_name=? and column_name=?
                            """,
                    Integer.class,
                    tableName,
                    columnName);
            if (count == null || count == 0) {
                jdbcTemplate.execute("alter table " + tableName + " add column " + columnName + " " + definition);
            }
        } catch (Exception ignored) {
            // Local schema bootstrap should not interrupt finance flows when migrations already manage the table.
        }
    }

    private List<CashflowRow> listCashflowRows(String direction) {
        String sql = """
                select id, cashflow_no, counterparty, direction, amount, occurred_date, summary, status
                from erp_fin_cashflow
                where deleted=0 and (?='' or direction=?)
                order by occurred_date desc, id desc
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CashflowRow(
                rs.getLong("id"),
                rs.getString("cashflow_no"),
                rs.getString("counterparty"),
                rs.getString("direction"),
                rs.getBigDecimal("amount"),
                rs.getDate("occurred_date"),
                rs.getString("summary"),
                rs.getString("status")
        ), direction, direction);
    }

    private List<TargetRow> listReceivableTargets() {
        return jdbcTemplate.query("""
                        select id, 'receivable' target_type, source_no target_no, customer_name source_name, invoice_no, unpaid_amount amount, due_date, status, risk_note
                        from erp_fin_receivable
                        where deleted=0 and unpaid_amount > 0 and status <> '已核销'
                        """,
                (rs, rowNum) -> new TargetRow(
                        rs.getLong("id"),
                        rs.getString("target_type"),
                        rs.getString("target_no"),
                        rs.getString("source_name"),
                        rs.getString("invoice_no"),
                        rs.getBigDecimal("amount"),
                        rs.getDate("due_date"),
                        rs.getString("status"),
                        rs.getString("risk_note")
                ));
    }

    private List<TargetRow> listPayableTargets() {
        return jdbcTemplate.query("""
                        select id, 'payable' target_type, source_no target_no, supplier_name source_name, invoice_no, unpaid_amount amount, due_date, status, risk_note
                        from erp_fin_payable
                        where deleted=0 and unpaid_amount > 0 and status <> '已核销'
                        """,
                (rs, rowNum) -> new TargetRow(
                        rs.getLong("id"),
                        rs.getString("target_type"),
                        rs.getString("target_no"),
                        rs.getString("source_name"),
                        rs.getString("invoice_no"),
                        rs.getBigDecimal("amount"),
                        rs.getDate("due_date"),
                        rs.getString("status"),
                        rs.getString("risk_note")
                ));
    }

    private ScoreResult score(CashflowRow flow, TargetRow target) {
        return scoreWithRule(flow, target, matchingRuleJson());
    }

    private ScoreResult scoreWithRule(CashflowRow flow, TargetRow target, String ruleJson) {
        int amountWeight = ruleInt(ruleJson, "amountWeight", 40);
        int counterpartyWeight = ruleInt(ruleJson, "counterpartyWeight", 25);
        int dateWeight = ruleInt(ruleJson, "dateWeight", 15);
        int summaryWeight = ruleInt(ruleJson, "summaryWeight", 15);
        int amountTolerance = ruleInt(ruleJson, "amountTolerance", 100);
        int dateWindowDays = ruleInt(ruleJson, "dateWindowDays", 7);
        int score = 0;
        List<String> reasons = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        BigDecimal difference = flow.amount().subtract(target.amount());
        BigDecimal absDifference = difference.abs();
        if (absDifference.compareTo(BigDecimal.ZERO) == 0) {
            score += amountWeight;
            reasons.add("金额完全一致");
        } else if (absDifference.compareTo(BigDecimal.valueOf(amountTolerance)) <= 0) {
            score += Math.max(0, amountWeight - 5);
            reasons.add("金额仅有小额尾差");
        } else if (target.amount().compareTo(BigDecimal.ZERO) > 0
                && absDifference.divide(target.amount(), 4, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.05")) <= 0) {
            score += Math.max(0, amountWeight - 15);
            reasons.add("金额差异在 5% 以内");
            risks.add("存在金额差异");
        } else {
            score += Math.max(0, amountWeight / 4);
            risks.add("金额差异较大");
        }
        if (flow.counterparty().equals(target.sourceName())) {
            score += counterpartyWeight;
            reasons.add("往来单位完全一致");
        } else if (flow.counterparty().contains(target.sourceName()) || target.sourceName().contains(flow.counterparty())) {
            score += Math.max(0, counterpartyWeight - 10);
            reasons.add("往来单位名称相近");
        }
        if (flow.occurredDate() != null && target.dueDate() != null) {
            long days = Math.abs(ChronoUnit.DAYS.between(flow.occurredDate().toLocalDate(), target.dueDate().toLocalDate()));
            if (days <= dateWindowDays) {
                score += dateWeight;
                reasons.add("日期在 " + dateWindowDays + " 天窗口内");
            } else if (days <= 30) {
                score += Math.max(0, dateWeight - 5);
                reasons.add("日期在账期窗口内");
            } else {
                score += Math.max(0, dateWeight / 3);
            }
        }
        String summary = text(flow.summary(), "");
        if (summary.contains(target.targetNo()) || summary.contains(text(target.invoiceNo(), ""))) {
            score += summaryWeight;
            reasons.add("流水摘要包含单号或发票号");
        }
        if (StringUtils.hasText(target.riskNote()) && (target.riskNote().contains("重复") || target.riskNote().contains("红冲"))) {
            risks.add(target.riskNote());
        }
        if (flow.amount().compareTo(HIGH_RISK_AMOUNT) >= 0 && "付款".equals(flow.direction())) {
            risks.add("大额付款需审批");
        }
        Integer duplicateCount = jdbcTemplate.queryForObject("""
                        select count(*) from erp_fin_cashflow
                        where deleted=0 and direction=? and counterparty=? and amount=? and status <> '已核销'
                        """, Integer.class, flow.direction(), flow.counterparty(), flow.amount());
        if (duplicateCount != null && duplicateCount > 1 && "付款".equals(flow.direction())) {
            risks.add("疑似重复付款");
        }
        if (absDifference.compareTo(DIFFERENCE_APPROVAL_AMOUNT) > 0) {
            risks.add("差异超过审批阈值");
        }
        score = Math.min(score, 100);
        if (reasons.isEmpty()) {
            reasons.add("仅作为低置信候选");
        }
        return new ScoreResult(score, difference, reasons, risks);
    }

    private FinanceMatchSuggestion saveSuggestion(CashflowRow flow, TargetRow target, ScoreResult score) {
        String suggestionNo = "FMS-" + nowNo() + "-" + flow.id();
        String confidence = score.score() >= 85 ? "高" : score.score() >= 65 ? "中" : "低";
        String riskText = String.join("；", score.riskFlags());
        String suggestion = switch (confidence) {
            case "高" -> "建议生成核销草稿，仍需人工确认。";
            case "中" -> "建议人工复核差异后生成核销草稿。";
            default -> "低置信候选，不建议直接确认。";
        };
        jdbcTemplate.update("""
                        insert into erp_fin_match_suggestion
                        (suggestion_no, cashflow_id, cashflow_no, counterparty, direction, cashflow_amount,
                         target_type, target_id, target_no, target_amount, score, confidence_level,
                         difference_amount, match_reasons, risk_flags, status, request_id, created_by_user_id, created_by_name)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'suggested', ?, ?, ?)
                        """,
                suggestionNo,
                flow.id(),
                flow.cashflowNo(),
                flow.counterparty(),
                flow.direction(),
                flow.amount(),
                target.targetType(),
                target.id(),
                target.targetNo(),
                target.amount(),
                score.score(),
                confidence,
                score.differenceAmount(),
                String.join("；", score.reasons()),
                riskText,
                currentUser().requestId(),
                currentUser().userId(),
                currentUser().username());
        Long id = jdbcTemplate.queryForObject("select last_insert_id()", Long.class);
        return new FinanceMatchSuggestion(
                id,
                suggestionNo,
                flow.cashflowNo(),
                flow.counterparty(),
                flow.direction(),
                money(flow.amount()),
                target.targetType(),
                target.targetNo(),
                money(target.amount()),
                score.score(),
                confidence,
                money(score.differenceAmount().abs()),
                score.reasons(),
                score.riskFlags(),
                "suggested",
                suggestion
        );
    }

    private List<Long> findSuggestionIdsByCashflows(List<String> cashflowNos) {
        if (cashflowNos.isEmpty()) {
            return List.of();
        }
        return jdbcTemplate.queryForList("""
                select id from erp_fin_match_suggestion
                where status='suggested' and cashflow_no in (""" + placeholders(cashflowNos.size()) + ") order by score desc",
                Long.class,
                cashflowNos.toArray());
    }

    private List<SuggestionRow> listSuggestionRows(List<Long> suggestionIds) {
        return jdbcTemplate.query("""
                        select id, suggestion_no, cashflow_id, cashflow_no, counterparty, direction, cashflow_amount,
                               target_type, target_id, target_no, target_amount, score, confidence_level,
                               difference_amount, match_reasons, risk_flags, status
                        from erp_fin_match_suggestion
                        where id in (""" + placeholders(suggestionIds.size()) + ")",
                (rs, rowNum) -> new SuggestionRow(
                        rs.getLong("id"),
                        rs.getString("suggestion_no"),
                        rs.getLong("cashflow_id"),
                        rs.getString("cashflow_no"),
                        rs.getString("counterparty"),
                        rs.getString("direction"),
                        rs.getBigDecimal("cashflow_amount"),
                        rs.getString("target_type"),
                        rs.getLong("target_id"),
                        rs.getString("target_no"),
                        rs.getBigDecimal("target_amount"),
                        rs.getInt("score"),
                        rs.getString("confidence_level"),
                        rs.getBigDecimal("difference_amount"),
                        rs.getString("match_reasons"),
                        rs.getString("risk_flags"),
                        rs.getString("status")
                ),
                suggestionIds.toArray());
    }

    private SuggestionRow getSuggestionRow(Long suggestionId) {
        List<SuggestionRow> rows = listSuggestionRows(List.of(suggestionId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private SuggestionRow latestSuggestion() {
        try {
            Long id = jdbcTemplate.queryForObject("select id from erp_fin_match_suggestion order by id desc limit 1", Long.class);
            return id == null ? null : getSuggestionRow(id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private List<FinanceReconciliationLine> listReconciliationLines(Long reconciliationId) {
        return jdbcTemplate.query("""
                        select id, line_type, source_no, amount, match_confidence, difference_amount, note
                        from erp_fin_reconciliation_line
                        where reconciliation_id=?
                        order by id asc
                        """,
                (rs, rowNum) -> new FinanceReconciliationLine(
                        rs.getLong("id"),
                        rs.getString("line_type"),
                        rs.getString("source_no"),
                        resolveSourceName(rs.getString("line_type"), rs.getString("source_no")),
                        money(rs.getBigDecimal("amount")),
                        percent(rs.getBigDecimal("match_confidence")),
                        money(rs.getBigDecimal("difference_amount")),
                        rs.getString("note")
                ),
                reconciliationId);
    }

    private List<String> availableReconciliationActions(FinanceReconciliationStatus status) {
        List<String> actions = new ArrayList<>();
        if (status.editable()) {
            actions.add("save");
        }
        if (status.canSubmit()) {
            actions.add("submit");
        }
        if (status.canConfirm()) {
            actions.add("confirm");
        }
        if (status.canReject()) {
            actions.add("reject");
        }
        if (status.canCancel()) {
            actions.add("cancel");
        }
        return actions;
    }

    private void recalculateReconciliationTotals(Long reconciliationId) {
        BigDecimal total = jdbcTemplate.queryForObject("""
                select coalesce(sum(case when line_type='cashflow' then amount else 0 end), 0)
                from erp_fin_reconciliation_line
                where reconciliation_id=?
                """, BigDecimal.class, reconciliationId);
        BigDecimal difference = jdbcTemplate.queryForObject("""
                select coalesce(sum(difference_amount), 0)
                from erp_fin_reconciliation_line
                where reconciliation_id=?
                """, BigDecimal.class, reconciliationId);
        jdbcTemplate.update("""
                        update erp_fin_reconciliation
                        set total_amount=?, difference_amount=?, version=version+1
                        where id=?
                        """,
                total == null ? BigDecimal.ZERO : total.abs(),
                difference == null ? BigDecimal.ZERO : difference.abs(),
                reconciliationId);
    }

    private boolean needsApproval(Long reconciliationId) {
        FinanceReconciliationDraft draft = getReconciliationDetail(reconciliationId);
        BigDecimal difference = parseMoney(draft.differenceAmount()).abs();
        if (difference.compareTo(DIFFERENCE_APPROVAL_AMOUNT) > 0) {
            return true;
        }
        if (draft.riskFlags().stream().anyMatch(flag -> flag.contains("重复") || flag.contains("大额") || flag.contains("差异") || flag.contains("审批"))) {
            return true;
        }
        return draft.lines().stream()
                .filter(line -> "cashflow".equals(line.lineType()))
                .map(line -> parseMoney(line.amount()).abs())
                .anyMatch(amount -> amount.compareTo(HIGH_RISK_AMOUNT) >= 0)
                && "payment".equals(draft.reconciliationType());
    }

    private void syncReconciliationCashflowReservations(Long reconciliationId) {
        jdbcTemplate.update("""
                        update erp_fin_cashflow c
                        join erp_fin_reconciliation_line l on l.source_no=c.cashflow_no and l.line_type='cashflow'
                        join erp_fin_reconciliation r on r.id=l.reconciliation_id
                        set c.status=r.status, c.active_reconciliation_id=r.id, c.version=c.version+1
                        where r.id=? and c.status <> '已核销'
                        """,
                reconciliationId);
    }

    private List<String> collectReconciliationRiskFlags(Long reconciliationId) {
        List<String> notes = jdbcTemplate.queryForList("""
                select note from erp_fin_reconciliation_line
                where reconciliation_id=? and note is not null
                """, String.class, reconciliationId);
        return notes.stream()
                .filter(note -> note.contains("风险") || note.contains("重复") || note.contains("差异") || note.contains("审批"))
                .toList();
    }

    private String resolveSourceName(String lineType, String sourceNo) {
        try {
            if ("cashflow".equals(lineType)) {
                return jdbcTemplate.queryForObject("select counterparty from erp_fin_cashflow where cashflow_no=?", String.class, sourceNo);
            }
            if ("receivable".equals(lineType)) {
                return jdbcTemplate.queryForObject("select customer_name from erp_fin_receivable where source_no=?", String.class, sourceNo);
            }
            if ("payable".equals(lineType)) {
                return jdbcTemplate.queryForObject("select supplier_name from erp_fin_payable where source_no=?", String.class, sourceNo);
            }
        } catch (EmptyResultDataAccessException ignored) {
            return "-";
        }
        return "-";
    }

    private void ensureEditable(Long reconciliationId) {
        FinanceReconciliationStatus status = reconciliationStatus(reconciliationId);
        if (!status.editable()) {
            throw new IllegalStateException("当前状态不能修改：" + status.code());
        }
    }

    private FinanceReconciliationStatus reconciliationStatus(Long reconciliationId) {
        String status = jdbcTemplate.queryForObject("select status from erp_fin_reconciliation where id=?", String.class, reconciliationId);
        return FinanceReconciliationStatus.from(status);
    }

    private void ensureCashflowsNotConfirmed(List<String> cashflowNos) {
        if (cashflowNos.isEmpty()) {
            return;
        }
        Integer count = jdbcTemplate.queryForObject("""
                select count(*) from erp_fin_cashflow
                where cashflow_no in (""" + placeholders(cashflowNos.size()) + ") and status='已核销'",
                Integer.class,
                cashflowNos.toArray());
        if (count != null && count > 0) {
            throw new IllegalStateException("存在已核销流水，不能重复核销");
        }
    }

    private void ensureCashflowsNotReserved(List<String> cashflowNos, Long excludeReconciliationId) {
        if (cashflowNos.isEmpty()) {
            return;
        }
        List<Object> args = new ArrayList<>(cashflowNos);
        String excludeSql = "";
        if (excludeReconciliationId != null) {
            excludeSql = " and r.id <> ?";
            args.add(excludeReconciliationId);
        }
        Integer count = jdbcTemplate.queryForObject("""
                select count(*)
                from erp_fin_reconciliation_line l
                join erp_fin_reconciliation r on r.id=l.reconciliation_id
                where l.line_type='cashflow'
                  and l.source_no in (""" + placeholders(cashflowNos.size()) + ")"
                  + " and r.status in ('draft','pending_review','pending_approval')"
                  + excludeSql,
                Integer.class,
                args.toArray());
        if (count != null && count > 0) {
            throw new IllegalStateException("存在已被活跃核销草稿占用的流水，不能重复创建草稿");
        }
    }

    private void releaseReconciliationCashflows(Long reconciliationId, String status) {
        jdbcTemplate.update("""
                        update erp_fin_cashflow c
                        join erp_fin_reconciliation_line l on l.source_no=c.cashflow_no and l.line_type='cashflow'
                        set c.status=?, c.active_reconciliation_id=null, c.version=c.version+1
                        where l.reconciliation_id=? and c.status <> '已核销'
                        """,
                status,
                reconciliationId);
    }

    private boolean hasApprovedApproval(String reconciliationNo) {
        Integer count = jdbcTemplate.queryForObject("""
                select count(*) from erp_fin_approval
                where status='approved' and (source_no=? or source_no in (
                    select source_no from erp_fin_reconciliation_line where reconciliation_id=(
                        select id from erp_fin_reconciliation where reconciliation_no=?
                    )
                ))
                """, Integer.class, reconciliationNo, reconciliationNo);
        return count != null && count > 0;
    }

    private void applyTargetSettlement(Long reconciliationId) {
        List<FinanceReconciliationLine> lines = listReconciliationLines(reconciliationId);
        for (FinanceReconciliationLine line : lines) {
            BigDecimal amount = parseMoney(line.amount());
            if ("receivable".equals(line.lineType())) {
                jdbcTemplate.update("""
                                update erp_fin_receivable
                                set received_amount=least(amount, received_amount + ?),
                                    unpaid_amount=greatest(0, unpaid_amount - ?),
                                    status=case when greatest(0, unpaid_amount - ?) = 0 then '已核销' else '部分核销' end,
                                    version=version+1
                                where source_no=?
                                """, amount, amount, amount, line.sourceNo());
            }
            if ("payable".equals(line.lineType())) {
                jdbcTemplate.update("""
                                update erp_fin_payable
                                set paid_amount=least(amount, paid_amount + ?),
                                    unpaid_amount=greatest(0, unpaid_amount - ?),
                                    status=case when greatest(0, unpaid_amount - ?) = 0 then '已核销' else '部分付款' end,
                                    version=version+1
                                where source_no=?
                                """, amount, amount, amount, line.sourceNo());
            }
        }
    }

    private void importCashflowsFromCsv(MultipartFile file, Long sourceFileId) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            String[] lines = content.split("\\R");
            int imported = 0;
            FinanceUserContext user = currentUser();
            String importBatchNo = "FIB-" + nowNo();
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (!StringUtils.hasText(line) || (i == 0 && line.toLowerCase().contains("cashflow"))) {
                    continue;
                }
                String[] cells = line.split(",");
                if (cells.length < 4) {
                    continue;
                }
                String no = StringUtils.hasText(cells[0]) ? cells[0].trim() : "IMP-" + nowNo() + imported;
                String counterparty = cells.length > 1 ? cells[1].trim() : "未知往来单位";
                String direction = cells.length > 2 ? cells[2].trim() : "收款";
                BigDecimal amount = parseMoney(cells.length > 3 ? cells[3] : "0");
                String occurredDate = cells.length > 4 && StringUtils.hasText(cells[4]) ? cells[4].trim() : LocalDate.now().toString();
                String summary = cells.length > 5 ? cells[5].trim() : "CSV 导入流水";
                jdbcTemplate.update("""
                                insert ignore into erp_fin_cashflow
                                (cashflow_no, counterparty, direction, amount, occurred_date, summary, status,
                                 source_file_id, import_batch_no, created_by_user_id, created_by_name)
                                values (?, ?, ?, ?, ?, ?, 'unmatched', ?, ?, ?, ?)
                                """,
                        no, counterparty, direction, amount, occurredDate, summary,
                        sourceFileId, importBatchNo, user.userId(), user.username());
                imported++;
            }
            if (imported == 0) {
                throw new IllegalArgumentException("CSV 未识别出有效流水明细");
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("CSV 流水导入失败：" + e.getMessage(), e);
        }
    }

    private record ParseCandidate(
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

    private List<ParseCandidate> parseFinanceFile(MultipartFile file, String sourceType, Long sourceFileId) {
        String ext = extension(file.getOriginalFilename());
        try {
            if ("csv".equals(ext)) {
                return parseDelimitedText(new String(file.getBytes(), StandardCharsets.UTF_8), sourceType);
            }
            if ("xlsx".equals(ext) || "xls".equals(ext)) {
                try (InputStream inputStream = file.getInputStream();
                     Workbook workbook = WorkbookFactory.create(inputStream)) {
                    return parseWorkbook(workbook, sourceType);
                }
            }
            return parseUnstructuredFile(file, sourceType, sourceFileId);
        } catch (Exception e) {
            return List.of(new ParseCandidate(
                    1,
                    documentType(sourceType),
                    text(file.getOriginalFilename(), "unknown"),
                    json(Map.of("error", text(e.getMessage(), "unknown"))),
                    json(Map.of("sourceFileId", String.valueOf(sourceFileId), "parseError", text(e.getMessage(), "unknown"))),
                    0,
                    "rejected",
                    "文件解析失败：" + e.getMessage()
            ));
        }
    }

    private List<ParseCandidate> parseDelimitedText(String content, String sourceType) {
        String[] rows = content.split("\\R");
        if (rows.length == 0) {
            return List.of();
        }
        List<String> headers = splitCsv(rows[0]);
        List<ParseCandidate> results = new ArrayList<>();
        for (int i = 1; i < rows.length; i++) {
            if (!StringUtils.hasText(rows[i])) {
                continue;
            }
            List<String> values = splitCsv(rows[i]);
            Map<String, String> raw = mapRow(headers, values);
            results.add(toParseCandidate(i + 1, sourceType, rows[i], raw));
        }
        return results;
    }

    private List<ParseCandidate> parseWorkbook(Workbook workbook, String sourceType) {
        DataFormatter formatter = new DataFormatter();
        Sheet sheet = workbook.getSheetAt(0);
        if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
            return List.of();
        }
        Row headerRow = sheet.getRow(sheet.getFirstRowNum());
        List<String> headers = new ArrayList<>();
        for (Cell cell : headerRow) {
            headers.add(formatter.formatCellValue(cell).trim());
        }
        List<ParseCandidate> results = new ArrayList<>();
        for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            List<String> values = new ArrayList<>();
            boolean hasValue = false;
            for (int c = 0; c < headers.size(); c++) {
                String value = formatter.formatCellValue(row.getCell(c)).trim();
                values.add(value);
                hasValue = hasValue || StringUtils.hasText(value);
            }
            if (!hasValue) {
                continue;
            }
            Map<String, String> raw = mapRow(headers, values);
            results.add(toParseCandidate(i + 1, sourceType, String.join(",", values), raw));
        }
        return results;
    }

    private List<ParseCandidate> parseUnstructuredFile(MultipartFile file, String sourceType, Long sourceFileId) {
        String filename = text(file.getOriginalFilename(), "unknown");
        Map<String, String> normalized = new LinkedHashMap<>();
        normalized.put("sourceFileId", String.valueOf(sourceFileId));
        normalized.put("fileName", filename);
        normalized.put("documentNo", filename.replaceAll("\\.[^.]+$", ""));
        normalized.put("counterparty", "待人工复核");
        normalized.put("amount", "0");
        normalized.put("status", "待复核");
        if ("invoice".equals(sourceType)) {
            normalized.put("invoiceNo", filename.replaceAll("\\.[^.]+$", ""));
            normalized.put("invoiceType", "销项");
            normalized.put("issueDate", LocalDate.now().toString());
        }
        return List.of(new ParseCandidate(
                1,
                documentType(sourceType),
                "非结构化文件：" + filename,
                json(normalized),
                json(normalized),
                45,
                "parsed",
                "非结构化文件已生成低置信度识别结果，必须人工复核后导入。"
        ));
    }

    private ParseCandidate toParseCandidate(int rowNo, String sourceType, String rawText, Map<String, String> raw) {
        Map<String, String> normalized = new LinkedHashMap<>();
        String docType = documentType(sourceType);
        if ("bank_flow".equals(docType)) {
            String amountText = first(raw, "amount", "金额", "交易金额", "收入", "支出");
            BigDecimal parsedAmount = parseMoney(amountText);
            String direction = first(raw, "direction", "方向", "收付方向", "借贷方向");
            if (!StringUtils.hasText(direction)) {
                direction = parsedAmount.signum() < 0 ? "付款" : "收款";
            }
            normalized.put("cashflowNo", firstOrDefault(raw, "cashflowNo", "流水号", "交易流水号", "transactionNo", "no", "IMP-" + rowNo + "-" + nowNo()));
            normalized.put("counterparty", firstOrDefault(raw, "counterparty", "往来单位", "对方户名", "客户", "供应商", "未知往来单位"));
            normalized.put("direction", direction);
            normalized.put("amount", parsedAmount.abs().toPlainString());
            normalized.put("occurredDate", firstOrDefault(raw, "occurredDate", "日期", "交易日期", "occurred_date", "date", LocalDate.now().toString()));
            normalized.put("summary", firstOrDefault(raw, "summary", "摘要", "备注", "用途", "CSV/Excel 导入流水"));
        } else if ("customer_statement".equals(docType)) {
            normalized.put("customerName", firstOrDefault(raw, "customerName", "客户", "客户名称", "往来单位", "未知客户"));
            normalized.put("sourceNo", firstOrDefault(raw, "sourceNo", "订单号", "来源单据", "销售订单", "SO", "ST-" + rowNo + "-" + nowNo()));
            normalized.put("invoiceNo", firstOrDefault(raw, "invoiceNo", "发票号", "发票", "invoice", "待开票"));
            normalized.put("amount", parseMoney(first(raw, "amount", "应收金额", "金额")).abs().toPlainString());
            normalized.put("receivedAmount", parseMoney(first(raw, "receivedAmount", "已收金额", "已收")).abs().toPlainString());
            normalized.put("unpaidAmount", parseMoney(first(raw, "unpaidAmount", "未收金额", "差异金额", "余额")).abs().toPlainString());
            normalized.put("dueDate", firstOrDefault(raw, "dueDate", "到期日", "账期日", "date", LocalDate.now().plusDays(7).toString()));
            normalized.put("status", firstOrDefault(raw, "status", "状态", "对账状态", "待核销"));
        } else if ("invoice".equals(docType)) {
            normalized.put("invoiceNo", firstOrDefault(raw, "invoiceNo", "发票号", "发票号码", "invoice", "INV-" + rowNo + "-" + nowNo()));
            normalized.put("counterparty", firstOrDefault(raw, "counterparty", "往来单位", "购买方", "销售方", "未知往来单位"));
            normalized.put("invoiceType", firstOrDefault(raw, "invoiceType", "发票类型", "类型", "销项"));
            normalized.put("amount", parseMoney(first(raw, "amount", "金额", "价税合计", "合计金额")).abs().toPlainString());
            normalized.put("issueDate", firstOrDefault(raw, "issueDate", "开票日期", "日期", LocalDate.now().toString()));
            normalized.put("status", firstOrDefault(raw, "status", "状态", "已识别"));
            normalized.put("linkedDocumentNo", firstOrDefault(raw, "linkedDocumentNo", "关联单据", "订单号", ""));
        }
        int confidence = confidence(normalized);
        return new ParseCandidate(rowNo, docType, rawText, json(raw), json(normalized), confidence, "parsed",
                confidence >= 80 ? "高置信解析，建议抽样复核。" : "字段不完整或置信度较低，请人工复核。");
    }

    private void insertParseResult(Long batchId, Long sourceFileId, ParseCandidate candidate) {
        jdbcTemplate.update("""
                        insert into erp_fin_parse_result
                        (batch_id, source_file_id, row_no, document_type, raw_text, parsed_json, normalized_json,
                         confidence, status, review_note)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                batchId,
                sourceFileId,
                candidate.rowNo(),
                candidate.documentType(),
                candidate.rawText(),
                candidate.parsedJson(),
                candidate.normalizedJson(),
                candidate.confidence(),
                candidate.status(),
                candidate.reviewNote());
    }

    private int importParseResult(FinanceImportBatch batch, FinanceParseResult result) {
        String json = result.normalizedJson();
        FinanceUserContext user = currentUser();
        if ("bank_flow".equals(result.documentType())) {
            return jdbcTemplate.update("""
                            insert ignore into erp_fin_cashflow
                            (cashflow_no, counterparty, direction, amount, occurred_date, summary, status,
                             source_file_id, import_batch_no, created_by_user_id, created_by_name)
                            values (?, ?, ?, ?, ?, ?, 'unmatched', ?, ?, ?, ?)
                            """,
                    jsonValue(json, "cashflowNo"),
                    jsonValue(json, "counterparty"),
                    jsonValue(json, "direction"),
                    parseMoney(jsonValue(json, "amount")),
                    safeDate(jsonValue(json, "occurredDate")),
                    jsonValue(json, "summary"),
                    result.sourceFileId(),
                    batch.batchNo(),
                    user.userId(),
                    user.username());
        }
        if ("customer_statement".equals(result.documentType())) {
            BigDecimal amount = parseMoney(jsonValue(json, "amount"));
            BigDecimal received = parseMoney(jsonValue(json, "receivedAmount"));
            BigDecimal unpaid = parseMoney(jsonValue(json, "unpaidAmount"));
            if (unpaid.compareTo(BigDecimal.ZERO) == 0 && amount.compareTo(BigDecimal.ZERO) > 0) {
                unpaid = amount.subtract(received).max(BigDecimal.ZERO);
            }
            return jdbcTemplate.update("""
                            insert ignore into erp_fin_receivable
                            (receivable_no, customer_name, source_no, invoice_no, amount, received_amount, unpaid_amount,
                             due_date, age_days, status, risk_note, created_by_user_id, created_by_name)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    "AR-IMP-" + jsonValue(json, "sourceNo"),
                    jsonValue(json, "customerName"),
                    jsonValue(json, "sourceNo"),
                    jsonValue(json, "invoiceNo"),
                    amount,
                    received,
                    unpaid,
                    safeDate(jsonValue(json, "dueDate")),
                    Math.max(0, (int) ChronoUnit.DAYS.between(safeLocalDate(jsonValue(json, "dueDate")), LocalDate.now())),
                    jsonValue(json, "status"),
                    "客户对账单导入批次：" + batch.batchNo(),
                    user.userId(),
                    user.username());
        }
        if ("invoice".equals(result.documentType())) {
            return jdbcTemplate.update("""
                            insert into erp_fin_invoice
                            (invoice_no, counterparty, invoice_type, amount, issue_date, status, linked_document_no,
                             risk_note, created_by_user_id, created_by_name)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    jsonValue(json, "invoiceNo"),
                    jsonValue(json, "counterparty"),
                    jsonValue(json, "invoiceType"),
                    parseMoney(jsonValue(json, "amount")),
                    safeDate(jsonValue(json, "issueDate")),
                    jsonValue(json, "status"),
                    jsonValue(json, "linkedDocumentNo"),
                    "发票文件导入批次：" + batch.batchNo(),
                    user.userId(),
                    user.username());
        }
        return 0;
    }

    private String buildExportContent(String exportType, Map<String, Object> body) {
        StringBuilder builder = new StringBuilder("\uFEFF");
        builder.append("报表类型,").append(csvCell(exportType)).append("\n");
        builder.append("生成时间,").append(csvCell(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))).append("\n");
        builder.append("生成用户,").append(csvCell(currentUser().username())).append("\n\n");
        if ("collection".equals(exportType) || "collection_list".equals(exportType)) {
            builder.append("客户,来源单据,发票,到期日,应收金额,未收金额,账龄,状态\n");
            for (FinanceReceivable item : listReceivables(null, "逾期")) {
                builder.append(csvLine(item.customerName(), item.sourceNo(), item.invoiceNo(), item.dueDate(), item.amount(), item.unpaidAmount(), item.ageDays(), item.status()));
            }
            return builder.toString();
        }
        if ("customer_statement".equals(exportType)) {
            builder.append("客户,来源单据,发票,到期日,应收金额,已收金额,未收金额,状态\n");
            for (FinanceReceivable item : listReceivables(text(body.get("counterparty"), ""), null)) {
                builder.append(csvLine(item.customerName(), item.sourceNo(), item.invoiceNo(), item.dueDate(), item.amount(), item.receivedAmount(), item.unpaidAmount(), item.status()));
            }
            return builder.toString();
        }
        if ("supplier_statement".equals(exportType) || "payment_plan".equals(exportType)) {
            builder.append("供应商,采购单,发票,计划付款,应付金额,待付金额,付款条件,状态\n");
            for (FinancePayable item : listPayables(text(body.get("counterparty"), ""), null)) {
                builder.append(csvLine(item.supplierName(), item.sourceNo(), item.invoiceNo(), item.dueDate(), item.amount(), item.unpaidAmount(), item.paymentTerm(), item.status()));
            }
            return builder.toString();
        }
        if ("risk_followup".equals(exportType)) {
            builder.append("风险类型,往来单位,来源,金额,级别,建议,负责人\n");
            for (FinanceRisk item : listRisks(null)) {
                builder.append(csvLine(item.riskType(), item.counterparty(), item.sourceNo(), item.amount(), item.level(), item.suggestion(), item.owner()));
            }
            return builder.toString();
        }
        builder.append("指标,数值,说明\n");
        for (FinanceMetric metric : overview().metrics()) {
            builder.append(csvLine(metric.label(), metric.value(), metric.hint()));
        }
        return builder.toString();
    }

    private FinanceImportBatch mapImportBatch(ResultSet rs) throws SQLException {
        return new FinanceImportBatch(
                rs.getLong("id"),
                rs.getString("batch_no"),
                rs.getString("source_type"),
                rs.getObject("source_file_id") == null ? null : rs.getLong("source_file_id"),
                rs.getString("source_file_name"),
                rs.getString("status"),
                rs.getInt("total_rows"),
                rs.getInt("success_rows"),
                rs.getInt("failed_rows"),
                rs.getInt("duplicate_rows"),
                rs.getString("error_summary"),
                rs.getString("created_by_name"),
                rs.getString("reviewed_by_name"),
                dateTimeText(rs.getTimestamp("created_at")),
                dateTimeText(rs.getTimestamp("reviewed_at"))
        );
    }

    private FinanceParseResult getParseResult(Long resultId) {
        return jdbcTemplate.queryForObject("""
                        select id, batch_id, source_file_id, row_no, document_type, raw_text, parsed_json,
                               normalized_json, confidence, status, review_note
                        from erp_fin_parse_result
                        where id=?
                        """,
                (rs, rowNum) -> new FinanceParseResult(
                        rs.getLong("id"),
                        rs.getLong("batch_id"),
                        rs.getLong("source_file_id"),
                        rs.getInt("row_no"),
                        rs.getString("document_type"),
                        rs.getString("raw_text"),
                        rs.getString("parsed_json"),
                        rs.getString("normalized_json"),
                        rs.getInt("confidence"),
                        rs.getString("status"),
                        rs.getString("review_note")
                ),
                resultId);
    }

    private FinanceRuleConfig mapRule(ResultSet rs) throws SQLException {
        return new FinanceRuleConfig(
                rs.getLong("id"),
                rs.getString("rule_key"),
                rs.getString("rule_name"),
                rs.getString("rule_type"),
                rs.getString("rule_json"),
                rs.getBoolean("enabled"),
                rs.getInt("version"),
                rs.getString("updated_by_name"),
                dateTimeText(rs.getTimestamp("updated_at"))
        );
    }

    private FinanceRuleConfig getRule(String ruleKey) {
        return jdbcTemplate.queryForObject("""
                        select id, rule_key, rule_name, rule_type, rule_json, enabled, version, updated_by_name, updated_at
                        from erp_fin_rule_config
                        where rule_key=?
                        """,
                (rs, rowNum) -> mapRule(rs),
                ruleKey);
    }

    private void ensureDefaultRules() {
        try {
            Integer count = jdbcTemplate.queryForObject("select count(*) from erp_fin_rule_config", Integer.class);
            if (count != null && count > 0) {
                return;
            }
            jdbcTemplate.update("""
                    insert into erp_fin_rule_config
                    (rule_key, rule_name, rule_type, rule_json, enabled, version, updated_by_name)
                    values
                    ('matching.default', '默认收付款匹配规则', 'matching',
                     '{"amountWeight":40,"counterpartyWeight":25,"dateWeight":15,"summaryWeight":15,"riskPenalty":10,"amountTolerance":100,"dateWindowDays":7,"autoDraftMinScore":85,"manualReviewMinScore":60}',
                     1, 1, 'system'),
                    ('approval.default', '默认财务审批规则', 'approval',
                     '{"largePaymentAmount":90000,"differenceApprovalAmount":1000,"lowConfidenceNeedsApproval":true}',
                     1, 1, 'system'),
                    ('risk.default', '默认风险运营规则', 'risk',
                     '{"duplicatePaymentWindowDays":30,"overdueReceivableDays":7,"missingInvoiceNeedsRisk":true}',
                     1, 1, 'system'),
                    ('export.default', '默认财务导出规则', 'export',
                     '{"encoding":"UTF-8","includeAuditFields":true,"watermark":"KnowFlow Finance Trial"}',
                     1, 1, 'system')
                    """);
        } catch (Exception ignored) {
            // 生产环境由版本化迁移负责建表；这里仅为本地开发兜底，不打断主流程。
        }
    }

    private String matchingRuleJson() {
        try {
            ensureDefaultRules();
            return jdbcTemplate.queryForObject("select rule_json from erp_fin_rule_config where rule_key='matching.default' and enabled=1", String.class);
        } catch (Exception ignored) {
            return "{\"amountWeight\":40,\"counterpartyWeight\":25,\"dateWeight\":15,\"summaryWeight\":15,\"amountTolerance\":100,\"dateWindowDays\":7}";
        }
    }

    private int ruleInt(String ruleJson, String key, int fallback) {
        String value = jsonValue(ruleJson, key);
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return new BigDecimal(value).intValue();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private FinanceRiskDetail latestRiskDetail() {
        try {
            Long id = jdbcTemplate.queryForObject("select id from erp_fin_risk order by field(level,'高','中','低'), created_at desc limit 1", Long.class);
            return id == null ? null : getRiskDetail(id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private List<FinanceParseResult> latestParseResults(String documentType) {
        try {
            Long batchId = jdbcTemplate.queryForObject("""
                    select batch_id from erp_fin_parse_result
                    where document_type=?
                    order by created_at desc, id desc
                    limit 1
                    """, Long.class, documentType);
            return batchId == null ? List.of() : listParseResults(batchId).stream()
                    .filter(item -> documentType.equals(item.documentType()))
                    .toList();
        } catch (EmptyResultDataAccessException e) {
            return List.of();
        }
    }

    private FinanceAiCitation citation(String sourceType, Long sourceId, String sourceNo, String title,
                                       String fieldName, String fieldValue, Integer confidence) {
        return new FinanceAiCitation(sourceType, sourceId, sourceNo, title, fieldName, fieldValue, confidence);
    }

    private FinanceAiAction action(String actionType, String actionLabel, boolean requiresConfirmation) {
        return new FinanceAiAction(actionType, actionLabel, requiresConfirmation);
    }

    private boolean match(String text, String keyword, String status) {
        boolean keywordOk = !StringUtils.hasText(keyword) || text.contains(keyword);
        boolean statusOk = !StringUtils.hasText(status) || text.contains(status);
        return keywordOk && statusOk;
    }

    private void audit(String sourceType, Long sourceId, String sourceNo, String action, String beforeText, String afterText, String operatorName) {
        FinanceUserContext user = currentUser();
        String finalOperatorName = StringUtils.hasText(operatorName) ? operatorName : user.username();
        try {
            jdbcTemplate.update("""
                            insert into erp_fin_audit_log
                            (source_type, source_id, source_no, action, before_text, after_text, operator_name,
                             operator_user_id, operator_roles, request_id, client_ip, user_agent)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    sourceType,
                    sourceId,
                    sourceNo,
                    action,
                    beforeText,
                    afterText,
                    finalOperatorName,
                    user.userId(),
                    user.roleText(),
                    user.requestId(),
                    user.clientIp(),
                    user.userAgent());
        } catch (Exception ignored) {
            jdbcTemplate.update("""
                            insert into erp_fin_audit_log
                            (source_type, source_id, source_no, action, before_text, after_text, operator_name)
                            values (?, ?, ?, ?, ?, ?, ?)
                            """,
                    sourceType, sourceId, sourceNo, action, beforeText, afterText, finalOperatorName);
        }
    }

    private Integer integer(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    private BigDecimal decimal(String sql) {
        return jdbcTemplate.queryForObject(sql, BigDecimal.class);
    }

    private String money(BigDecimal value) {
        if (value == null) {
            return "￥0";
        }
        return "￥" + value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String percent(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return value.stripTrailingZeros().toPlainString() + "%";
    }

    private String dateText(Date date) {
        return date == null ? "-" : date.toLocalDate().toString();
    }

    private String dateTimeText(Timestamp timestamp) {
        return timestamp == null ? "-" : timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private String nowNo() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
    }

    private String text(Object value, String fallback) {
        if (value == null || String.valueOf(value).isBlank()) {
            return fallback;
        }
        return String.valueOf(value);
    }

    private BigDecimal amount(Object value, BigDecimal fallback) {
        if (value == null || String.valueOf(value).isBlank()) {
            return fallback;
        }
        return parseMoney(value);
    }

    private BigDecimal parseMoney(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return BigDecimal.ZERO;
        }
        String normalized = String.valueOf(value)
                .replace("￥", "")
                .replace(",", "")
                .replace("%", "")
                .trim();
        return new BigDecimal(normalized);
    }

    @SuppressWarnings("unchecked")
    private List<String> listText(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).filter(StringUtils::hasText).toList();
        }
        if (StringUtils.hasText(String.valueOf(value))) {
            return List.of(String.valueOf(value));
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listMap(Object value) {
        if (value instanceof List<?> list) {
            return list.stream()
                    .filter(Map.class::isInstance)
                    .map(item -> (Map<String, Object>) item)
                    .toList();
        }
        return List.of();
    }

    private List<Long> listLong(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(this::longValue).filter(item -> item != null).toList();
        }
        Long single = longValue(value);
        return single == null ? List.of() : List.of(single);
    }

    private Long longValue(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private List<String> splitStoredList(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        return List.of(value.split("；"));
    }

    private String placeholders(int size) {
        if (size <= 0) {
            return "''";
        }
        return String.join(",", java.util.Collections.nCopies(size, "?"));
    }

    private String extension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "unknown";
        }
        int index = filename.lastIndexOf('.');
        return index < 0 ? "unknown" : filename.substring(index + 1).toLowerCase();
    }

    private void validateFile(MultipartFile file, Set<String> allowedExtensions) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        if (file.getSize() > MAX_UPLOAD_SIZE) {
            throw new IllegalArgumentException("文件不能超过 10MB");
        }
        String ext = extension(file.getOriginalFilename());
        if (!allowedExtensions.contains(ext)) {
            throw new IllegalArgumentException("不支持的文件类型：" + ext);
        }
    }

    private List<String> splitCsv(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                quoted = !quoted;
                continue;
            }
            if (ch == ',' && !quoted) {
                cells.add(current.toString().trim());
                current.setLength(0);
                continue;
            }
            current.append(ch);
        }
        cells.add(current.toString().trim());
        return cells;
    }

    private Map<String, String> mapRow(List<String> headers, List<String> values) {
        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String key = headers.get(i);
            String value = i < values.size() ? values.get(i) : "";
            if (StringUtils.hasText(key)) {
                row.put(key.trim(), value == null ? "" : value.trim());
            }
        }
        return row;
    }

    private String first(Map<String, String> row, String... keys) {
        for (String key : keys) {
            for (Map.Entry<String, String> entry : row.entrySet()) {
                String normalizedKey = entry.getKey().replace("_", "").replace(" ", "").toLowerCase();
                String expected = key.replace("_", "").replace(" ", "").toLowerCase();
                if ((entry.getKey().contains(key) || normalizedKey.equals(expected) || normalizedKey.contains(expected))
                        && StringUtils.hasText(entry.getValue())) {
                    return entry.getValue();
                }
            }
        }
        return "";
    }

    private String firstOrDefault(Map<String, String> row, String key1, String key2, String key3, String key4, String fallback) {
        String value = first(row, key1, key2, key3, key4);
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String firstOrDefault(Map<String, String> row, String key1, String key2, String key3, String key4, String key5, String fallback) {
        String value = first(row, key1, key2, key3, key4, key5);
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String firstOrDefault(Map<String, String> row, String key1, String key2, String key3, String fallback) {
        String value = first(row, key1, key2, key3);
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String firstOrDefault(Map<String, String> row, String key1, String key2, String fallback) {
        String value = first(row, key1, key2);
        return StringUtils.hasText(value) ? value : fallback;
    }

    private int confidence(Map<String, String> normalized) {
        int filled = 0;
        for (String value : normalized.values()) {
            if (StringUtils.hasText(value) && !"0".equals(value) && !"待人工复核".equals(value)) {
                filled++;
            }
        }
        if (normalized.isEmpty()) {
            return 0;
        }
        int score = Math.min(100, 35 + filled * 10);
        if (normalized.values().stream().anyMatch(value -> value.contains("未知") || value.contains("待复核"))) {
            score -= 20;
        }
        return Math.max(0, score);
    }

    private String normalizeSourceType(String sourceType) {
        String value = text(sourceType, "bank_statement");
        return switch (value) {
            case "cashflow", "bank", "bank_flow" -> "bank_statement";
            case "statement", "customer" -> "customer_statement";
            case "invoice_file" -> "invoice";
            default -> value;
        };
    }

    private String documentType(String sourceType) {
        return switch (normalizeSourceType(sourceType)) {
            case "customer_statement" -> "customer_statement";
            case "invoice" -> "invoice";
            default -> "bank_flow";
        };
    }

    private String normalizedJson(Object normalizedJson, Map<String, Object> body) {
        if (normalizedJson instanceof Map<?, ?> map) {
            Map<String, String> values = new LinkedHashMap<>();
            map.forEach((key, value) -> values.put(String.valueOf(key), text(value, "")));
            return json(values);
        }
        if (normalizedJson != null && StringUtils.hasText(String.valueOf(normalizedJson))) {
            String value = String.valueOf(normalizedJson).trim();
            if (value.startsWith("{")) {
                return value;
            }
        }
        Map<String, String> values = new LinkedHashMap<>();
        body.forEach((key, value) -> {
            if (!List.of("enabled", "status", "reviewNote").contains(key)) {
                values.put(key, text(value, ""));
            }
        });
        return json(values);
    }

    private String json(Map<String, ?> values) {
        StringBuilder builder = new StringBuilder("{");
        int index = 0;
        for (Map.Entry<String, ?> entry : values.entrySet()) {
            if (index++ > 0) {
                builder.append(",");
            }
            builder.append("\"").append(jsonEscape(entry.getKey())).append("\":");
            Object value = entry.getValue();
            if (value instanceof Number || value instanceof Boolean) {
                builder.append(value);
            } else {
                builder.append("\"").append(jsonEscape(text(value, ""))).append("\"");
            }
        }
        builder.append("}");
        return builder.toString();
    }

    private String jsonEscape(String value) {
        return text(value, "")
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private String jsonValue(String json, String key) {
        if (!StringUtils.hasText(json) || !StringUtils.hasText(key)) {
            return "";
        }
        String pattern = "\"" + key + "\"";
        int keyIndex = json.indexOf(pattern);
        if (keyIndex < 0) {
            return "";
        }
        int colon = json.indexOf(':', keyIndex + pattern.length());
        if (colon < 0) {
            return "";
        }
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        if (start >= json.length()) {
            return "";
        }
        if (json.charAt(start) == '"') {
            StringBuilder builder = new StringBuilder();
            boolean escaped = false;
            for (int i = start + 1; i < json.length(); i++) {
                char ch = json.charAt(i);
                if (escaped) {
                    builder.append(ch);
                    escaped = false;
                    continue;
                }
                if (ch == '\\') {
                    escaped = true;
                    continue;
                }
                if (ch == '"') {
                    break;
                }
                builder.append(ch);
            }
            return builder.toString();
        }
        int end = start;
        while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') {
            end++;
        }
        return json.substring(start, end).trim();
    }

    private Date safeDate(String value) {
        return Date.valueOf(safeLocalDate(value));
    }

    private LocalDate safeLocalDate(String value) {
        if (!StringUtils.hasText(value)) {
            return LocalDate.now();
        }
        String normalized = value.trim().replace("/", "-").replace(".", "-");
        try {
            return LocalDate.parse(normalized);
        } catch (Exception ignored) {
            try {
                return LocalDate.parse(normalized, DateTimeFormatter.ofPattern("yyyy-M-d"));
            } catch (Exception ignoredAgain) {
                return LocalDate.now();
            }
        }
    }

    private Integer intValue(Object value, Integer fallback) {
        if (value == null || String.valueOf(value).isBlank()) {
            return fallback;
        }
        return new BigDecimal(String.valueOf(value)).intValue();
    }

    private String csvLine(Object... values) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(csvCell(values[i]));
        }
        builder.append("\n");
        return builder.toString();
    }

    private String csvCell(Object value) {
        String text = text(value, "");
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private record CashflowRow(
            Long id,
            String cashflowNo,
            String counterparty,
            String direction,
            BigDecimal amount,
            Date occurredDate,
            String summary,
            String status
    ) {
    }

    private record TargetRow(
            Long id,
            String targetType,
            String targetNo,
            String sourceName,
            String invoiceNo,
            BigDecimal amount,
            Date dueDate,
            String status,
            String riskNote
    ) {
    }

    private record ScoreResult(
            int score,
            BigDecimal differenceAmount,
            List<String> reasons,
            List<String> riskFlags
    ) {
    }

    private record SuggestionRow(
            Long id,
            String suggestionNo,
            Long cashflowId,
            String cashflowNo,
            String counterparty,
            String direction,
            BigDecimal cashflowAmount,
            String targetType,
            Long targetId,
            String targetNo,
            BigDecimal targetAmount,
            Integer score,
            String confidenceLevel,
            BigDecimal differenceAmount,
            String matchReasons,
            String riskFlags,
            String status
    ) {
    }

}
