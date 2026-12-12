package com.yupi.yuaiagent.knowflow.erp.warehouse.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class WarehouseCountService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public WarehouseCountService(@Qualifier("erpDataSource") DataSource erpDataSource, ObjectMapper objectMapper) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listCountPlans(Map<String, Object> params) {
        Query query = new Query("select * from erp_inventory_count_plan where deleted = 0");
        query.eq("warehouse_code", params.get("warehouseCode"));
        query.eq("status", params.get("status"));
        query.eq("count_type", params.get("countType"));
        if (StringUtils.hasText(text(params.get("keyword"), ""))) {
            query.append(" and (plan_no like ? or plan_name like ?)");
            String keyword = "%" + text(params.get("keyword"), "") + "%";
            query.add(keyword, keyword);
        }
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    public Map<String, Object> getCountPlanDetail(String planNo) {
        Map<String, Object> detail = map();
        detail.put("plan", queryOne("select * from erp_inventory_count_plan where deleted = 0 and plan_no = ? limit 1", planNo));
        detail.put("tasks", queryForRows("select * from erp_inventory_count_task where deleted = 0 and plan_no = ? order by location_code, task_no", planNo));
        detail.put("lines", queryForRows("select * from erp_inventory_count_line where deleted = 0 and plan_no = ? order by task_no, line_no", planNo));
        detail.put("results", queryForRows("""
                select r.* from erp_inventory_count_result r
                join erp_inventory_count_line l on l.line_no = r.line_no
                where r.deleted = 0 and l.deleted = 0 and l.plan_no = ?
                order by r.created_at desc
                """, planNo));
        detail.put("approvals", queryForRows("""
                select a.* from erp_warehouse_approval a
                join erp_inventory_count_line l on l.source_adjustment_no = a.biz_no
                where a.deleted = 0 and l.deleted = 0 and l.plan_no = ?
                order by a.created_at desc
                """, planNo));
        detail.put("audits", queryForRows("select * from erp_warehouse_audit_log where deleted = 0 and biz_no = ? order by created_at desc", planNo));
        detail.put("report", countReport(planNo));
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> createCountPlan(Map<String, Object> body) {
        String planNo = text(body.get("planNo"), "CNT" + nowNo());
        if (exists("select count(1) from erp_inventory_count_plan where deleted = 0 and plan_no = ?", planNo)) {
            return getCountPlanDetail(planNo);
        }
        String warehouseCode = text(body.get("warehouseCode"), "WH-EAST-FG");
        String warehouseName = warehouseName(warehouseCode, text(body.get("warehouseName"), "华东成品仓"));
        checkWarehousePermission(body, warehouseCode, "count_plan_create");
        jdbcTemplate.update("""
                        insert into erp_inventory_count_plan
                        (plan_no, plan_name, count_type, warehouse_code, warehouse_name, scope_type, scope_value,
                         blind_count, recount_threshold_qty, recount_threshold_rate, status, owner_name, created_by, remark, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'draft', ?, ?, ?, 0)
                        """,
                planNo,
                text(body.get("planName"), "Cycle count " + planNo),
                text(body.get("countType"), "cycle_count"),
                warehouseCode,
                warehouseName,
                text(body.get("scopeType"), "warehouse"),
                text(body.get("scopeValue"), warehouseCode),
                bool(body.get("blindCount"), true) ? 1 : 0,
                decimal(body.get("recountThresholdQty"), new BigDecimal("5")),
                decimal(body.get("recountThresholdRate"), new BigDecimal("5")),
                operatorName(body),
                operatorName(body),
                text(body.get("remark"), "Phase 4 count plan"));
        audit("inventory_count_plan", planNo, "create", null, "draft", operatorName(body), "Inventory count plan created", body);
        return getCountPlanDetail(planNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> publishCountPlan(String planNo, Map<String, Object> body) {
        Map<String, Object> idempotent = findIdempotent(body, "inventory_count_plan", planNo, "publish");
        if (!idempotent.isEmpty()) {
            return idempotent;
        }
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", planNo);
        checkWarehousePermission(body, text(plan.get("warehouseCode"), ""), "count_plan_publish");
        String beforeStatus = text(plan.get("status"), "draft");
        if (!"draft".equals(beforeStatus)) {
            return getCountPlanDetail(planNo);
        }
        List<Map<String, Object>> balances = countScopeBalances(plan);
        if (balances.isEmpty()) {
            throw new IllegalStateException("No inventory balance matched count plan scope: " + planNo);
        }
        Map<String, String> taskByLocation = new LinkedHashMap<>();
        int index = 1;
        for (Map<String, Object> balance : balances) {
            String locationCode = text(balance.get("locationCode"), "NO-LOCATION");
            String taskNo = taskByLocation.computeIfAbsent(locationCode, key -> createCountTask(plan, key, indexOf(taskByLocation.size() + 1), body));
            createCountLine(plan, taskNo, balance);
            index++;
        }
        for (String taskNo : taskByLocation.values()) {
            int lineCount = toInt(sum("select count(1) from erp_inventory_count_line where deleted = 0 and task_no = ?", taskNo), 0);
            jdbcTemplate.update("update erp_inventory_count_task set line_count = ? where task_no = ?", lineCount, taskNo);
        }
        jdbcTemplate.update("update erp_inventory_count_plan set status = 'released', released_at = current_timestamp where plan_no = ?", planNo);
        audit("inventory_count_plan", planNo, "publish", beforeStatus, "released", operatorName(body), "Generated count tasks and lines", body);
        Map<String, Object> detail = getCountPlanDetail(planNo);
        rememberIdempotent(body, "inventory_count_plan", planNo, "publish", detail);
        return detail;
    }

    public List<Map<String, Object>> listCountTasks(Map<String, Object> params) {
        Query query = new Query("select * from erp_inventory_count_task where deleted = 0");
        query.eq("plan_no", params.get("planNo"));
        query.eq("warehouse_code", params.get("warehouseCode"));
        query.eq("status", params.get("status"));
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    public Map<String, Object> getCountTaskDetail(String taskNo) {
        Map<String, Object> detail = map();
        detail.put("task", queryOne("select * from erp_inventory_count_task where deleted = 0 and task_no = ? limit 1", taskNo));
        detail.put("lines", queryForRows("select * from erp_inventory_count_line where deleted = 0 and task_no = ? order by line_no", taskNo));
        detail.put("results", queryForRows("select * from erp_inventory_count_result where deleted = 0 and task_no = ? order by created_at desc", taskNo));
        detail.put("audits", queryForRows("select * from erp_warehouse_audit_log where deleted = 0 and biz_no = ? order by created_at desc", taskNo));
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> startCountTask(String taskNo, Map<String, Object> body) {
        Map<String, Object> task = require("erp_inventory_count_task", "task_no", taskNo);
        checkWarehousePermission(body, text(task.get("warehouseCode"), ""), "count_task_execute");
        String before = text(task.get("status"), "released");
        if (!List.of("released", "recount_pending").contains(before)) {
            return getCountTaskDetail(taskNo);
        }
        String next = "recount_pending".equals(before) ? "recounting" : "counting";
        jdbcTemplate.update("""
                        update erp_inventory_count_task
                        set status = ?, assignee_name = ?, started_at = coalesce(started_at, current_timestamp)
                        where task_no = ?
                        """,
                next, operatorName(body), taskNo);
        jdbcTemplate.update("update erp_inventory_count_plan set status = 'counting' where plan_no = ? and status in ('released','counting')", task.get("planNo"));
        audit("inventory_count_task", taskNo, "start", before, next, operatorName(body), "Count task started", body);
        return getCountTaskDetail(taskNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> submitCountTask(String taskNo, Map<String, Object> body) {
        Map<String, Object> idempotent = findIdempotent(body, "inventory_count_task", taskNo, "submit");
        if (!idempotent.isEmpty()) {
            return idempotent;
        }
        Map<String, Object> task = require("erp_inventory_count_task", "task_no", taskNo);
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", text(task.get("planNo"), ""));
        checkWarehousePermission(body, text(task.get("warehouseCode"), ""), "count_task_submit");
        if (List.of("completed", "approval_pending").contains(text(task.get("status"), ""))) {
            return getCountTaskDetail(taskNo);
        }
        CountOutcome outcome = applyCountResults(taskNo, plan, body, 1, false);
        String nextStatus = outcome.needRecount() ? "recount_pending" : outcome.hasVariance() ? "approval_pending" : "completed";
        jdbcTemplate.update("""
                        update erp_inventory_count_task
                        set status = ?, submitted_at = current_timestamp, completed_at = case when ? = 'completed' then current_timestamp else completed_at end,
                            variance_count = ?
                        where task_no = ?
                        """,
                nextStatus, nextStatus, outcome.varianceCount(), taskNo);
        jdbcTemplate.update("update erp_inventory_count_plan set status = ? where plan_no = ?",
                outcome.needRecount() ? "recount_pending" : outcome.hasVariance() ? "approval_pending" : "completed",
                plan.get("planNo"));
        audit("inventory_count_task", taskNo, "submit", text(task.get("status"), ""), nextStatus, operatorName(body), "Count result submitted", body);
        Map<String, Object> detail = getCountTaskDetail(taskNo);
        rememberIdempotent(body, "inventory_count_task", taskNo, "submit", detail);
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> submitRecountTask(String taskNo, Map<String, Object> body) {
        Map<String, Object> idempotent = findIdempotent(body, "inventory_count_task", taskNo, "recount");
        if (!idempotent.isEmpty()) {
            return idempotent;
        }
        Map<String, Object> task = require("erp_inventory_count_task", "task_no", taskNo);
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", text(task.get("planNo"), ""));
        checkWarehousePermission(body, text(task.get("warehouseCode"), ""), "count_task_recount");
        CountOutcome outcome = applyCountResults(taskNo, plan, body, 2, true);
        String nextStatus = outcome.hasVariance() ? "approval_pending" : "completed";
        jdbcTemplate.update("""
                        update erp_inventory_count_task
                        set status = ?, submitted_at = current_timestamp, completed_at = case when ? = 'completed' then current_timestamp else completed_at end,
                            variance_count = ?
                        where task_no = ?
                        """,
                nextStatus, nextStatus, outcome.varianceCount(), taskNo);
        jdbcTemplate.update("update erp_inventory_count_plan set status = ? where plan_no = ?",
                outcome.hasVariance() ? "approval_pending" : "completed",
                plan.get("planNo"));
        audit("inventory_count_task", taskNo, "recount_submit", text(task.get("status"), ""), nextStatus, operatorName(body), "Recount submitted", body);
        Map<String, Object> detail = getCountTaskDetail(taskNo);
        rememberIdempotent(body, "inventory_count_task", taskNo, "recount", detail);
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> analyzeCountVariance(String planNo, Map<String, Object> body) {
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", planNo);
        checkWarehousePermission(body, text(plan.get("warehouseCode"), ""), "count_variance_analyze");
        List<Map<String, Object>> lines = queryForRows("""
                select * from erp_inventory_count_line
                where deleted = 0 and plan_no = ? and variance_qty <> 0
                order by abs(variance_qty) desc, line_no
                """, planNo);
        List<Map<String, Object>> analyses = new ArrayList<>();
        for (Map<String, Object> line : lines) {
            List<Map<String, Object>> sources = varianceSources(line);
            BigDecimal variance = decimal(line.get("varianceQty"), BigDecimal.ZERO);
            String reasonCode = suggestedReasonCode(line, sources);
            String possibleReason = variance.compareTo(BigDecimal.ZERO) < 0
                    ? "Possible missed scan, wrong location, unposted outbound, or quality/freeze status not handled."
                    : "Possible unposted inbound, wrong location transfer, duplicate receipt, or delayed adjustment posting.";
            String riskLevel = riskLevel(line);
            jdbcTemplate.update("""
                            update erp_inventory_count_line
                            set ai_reason = ?, reason_code = ?, risk_level = ?, source_refs_json = ?
                            where line_no = ?
                            """,
                    possibleReason,
                    reasonCode,
                    riskLevel,
                    toJson(sources),
                    line.get("lineNo"));
            Map<String, Object> analysis = map();
            analysis.put("lineNo", line.get("lineNo"));
            analysis.put("itemCode", line.get("itemCode"));
            analysis.put("itemName", line.get("itemName"));
            analysis.put("varianceQty", variance);
            analysis.put("possibleReason", possibleReason);
            analysis.put("reasonCode", reasonCode);
            analysis.put("riskLevel", riskLevel);
            analysis.put("needRecount", bool(line.get("needRecount"), false));
            analysis.put("needApproval", bool(line.get("needApproval"), true));
            analysis.put("suggestedAction", bool(line.get("needRecount"), false)
                    ? "Run recount before adjustment approval."
                    : "Create inventory adjustment approval after supervisor review.");
            analysis.put("sources", sources);
            analyses.add(analysis);
        }
        Map<String, Object> result = map();
        result.put("planNo", planNo);
        result.put("analyses", analyses);
        result.put("summary", "AI variance analysis completed. All adjustment changes still require approval.");
        result.put("sources", List.of(source("inventory_count_plan", planNo, "Variance lines and recent warehouse records")));
        aiAction("count_variance_analyze", planNo, body, "Count variance analysis for " + planNo, "high", result);
        audit("inventory_count_plan", planNo, "variance_analyze", text(plan.get("status"), ""), text(plan.get("status"), ""), operatorName(body), "AI variance analysis completed", body);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> createCountAdjustments(String planNo, Map<String, Object> body) {
        Map<String, Object> idempotent = findIdempotent(body, "inventory_count_plan", planNo, "create_adjustments");
        if (!idempotent.isEmpty()) {
            return idempotent;
        }
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", planNo);
        checkWarehousePermission(body, text(plan.get("warehouseCode"), ""), "count_adjustment_submit");
        List<Map<String, Object>> lines = queryForRows("""
                select * from erp_inventory_count_line
                where deleted = 0 and plan_no = ? and variance_qty <> 0 and need_recount = 0
                  and (source_adjustment_no is null or source_adjustment_no = '')
                order by line_no
                """, planNo);
        List<Map<String, Object>> approvals = new ArrayList<>();
        for (Map<String, Object> line : lines) {
            String adjustmentNo = "ADJ" + text(line.get("lineNo"), "");
            String approvalNo = "APR" + adjustmentNo;
            BigDecimal beforeQty = decimal(line.get("bookQty"), BigDecimal.ZERO);
            BigDecimal afterQty = beforeQty.add(decimal(line.get("varianceQty"), BigDecimal.ZERO));
            if (!exists("select count(1) from erp_inventory_adjustment where adjustment_no = ?", adjustmentNo)) {
                jdbcTemplate.update("""
                                insert into erp_inventory_adjustment
                                (adjustment_no, adjustment_type, item_code, item_name, warehouse_code, location_code, lot_no,
                                 before_qty, after_qty, reason, status, deleted)
                                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending_approval', 0)
                                """,
                        adjustmentNo,
                        afterQty.compareTo(beforeQty) >= 0 ? "gain" : "loss",
                        line.get("itemCode"),
                        line.get("itemName"),
                        line.get("warehouseCode"),
                        line.get("locationCode"),
                        line.get("lotNo"),
                        beforeQty,
                        afterQty,
                        "Count variance " + line.get("lineNo") + ": " + text(line.get("aiReason"), text(line.get("reasonCode"), "Manual count variance")));
            }
            if (!exists("select count(1) from erp_warehouse_approval where approval_no = ?", approvalNo)) {
                jdbcTemplate.update("""
                                insert into erp_warehouse_approval
                                (approval_no, biz_type, biz_no, title, risk_level, status, applicant_name, deleted)
                                values (?, 'inventory_adjustment', ?, ?, ?, 'pending', ?, 0)
                                """,
                        approvalNo,
                        adjustmentNo,
                        "Count adjustment approval " + adjustmentNo,
                        text(line.get("riskLevel"), "high"),
                        operatorName(body));
                jdbcTemplate.update("""
                                insert into erp_warehouse_approval_line
                                (approval_no, line_no, item_code, item_name, before_qty, after_qty, reason, deleted)
                                values (?, ?, ?, ?, ?, ?, ?, 0)
                                """,
                        approvalNo,
                        text(line.get("lineNo"), ""),
                        line.get("itemCode"),
                        line.get("itemName"),
                        beforeQty,
                        afterQty,
                        text(line.get("aiReason"), text(line.get("reasonCode"), "Count variance")));
            }
            jdbcTemplate.update("""
                            update erp_inventory_count_line
                            set source_adjustment_no = ?, source_approval_no = ?, line_status = 'approval_pending', need_approval = 1
                            where line_no = ?
                            """,
                    adjustmentNo, approvalNo, line.get("lineNo"));
            approvals.add(queryOne("select * from erp_warehouse_approval where approval_no = ? limit 1", approvalNo));
        }
        jdbcTemplate.update("update erp_inventory_count_plan set status = 'approval_pending' where plan_no = ?", planNo);
        audit("inventory_count_plan", planNo, "create_adjustments", text(plan.get("status"), ""), "approval_pending", operatorName(body), "Count variance approvals created", body);
        Map<String, Object> result = map();
        result.put("planNo", planNo);
        result.put("createdApprovals", approvals);
        result.put("detail", getCountPlanDetail(planNo));
        rememberIdempotent(body, "inventory_count_plan", planNo, "create_adjustments", result);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> completeCountPlan(String planNo, Map<String, Object> body) {
        Map<String, Object> plan = require("erp_inventory_count_plan", "plan_no", planNo);
        checkWarehousePermission(body, text(plan.get("warehouseCode"), ""), "count_plan_complete");
        BigDecimal blocking = sum("""
                select count(1) from erp_inventory_count_line
                where deleted = 0 and plan_no = ?
                  and line_status in ('pending','recount_pending','variance_pending','approval_pending')
                """, planNo);
        if (blocking.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Count plan still has pending variance or approval lines.");
        }
        jdbcTemplate.update("update erp_inventory_count_plan set status = 'completed', completed_at = current_timestamp where plan_no = ?", planNo);
        jdbcTemplate.update("update erp_inventory_count_task set status = 'completed', completed_at = coalesce(completed_at, current_timestamp) where plan_no = ? and status <> 'completed'", planNo);
        audit("inventory_count_plan", planNo, "complete", text(plan.get("status"), ""), "completed", operatorName(body), "Count plan completed", body);
        return getCountPlanDetail(planNo);
    }

    public Map<String, Object> countReport(String planNo) {
        Map<String, Object> result = map();
        Map<String, Object> plan = queryOneOrEmpty("select * from erp_inventory_count_plan where deleted = 0 and plan_no = ? limit 1", planNo);
        result.put("plan", plan);
        result.put("lineCount", sum("select count(1) from erp_inventory_count_line where deleted = 0 and plan_no = ?", planNo));
        result.put("varianceCount", sum("select count(1) from erp_inventory_count_line where deleted = 0 and plan_no = ? and variance_qty <> 0", planNo));
        result.put("gainQty", sum("select coalesce(sum(variance_qty), 0) from erp_inventory_count_line where deleted = 0 and plan_no = ? and variance_qty > 0", planNo));
        result.put("lossQty", sum("select coalesce(sum(variance_qty), 0) from erp_inventory_count_line where deleted = 0 and plan_no = ? and variance_qty < 0", planNo));
        result.put("varianceAmount", sum("select coalesce(sum(abs(variance_amount)), 0) from erp_inventory_count_line where deleted = 0 and plan_no = ?", planNo));
        result.put("recountPending", sum("select count(1) from erp_inventory_count_line where deleted = 0 and plan_no = ? and need_recount = 1", planNo));
        result.put("approvalPending", sum("select count(1) from erp_inventory_count_line where deleted = 0 and plan_no = ? and line_status = 'approval_pending'", planNo));
        result.put("adjustedCount", sum("select count(1) from erp_inventory_count_line where deleted = 0 and plan_no = ? and line_status = 'adjusted'", planNo));
        result.put("riskDistribution", queryForRows("""
                select risk_level, count(1) as count
                from erp_inventory_count_line
                where deleted = 0 and plan_no = ?
                group by risk_level
                """, planNo));
        result.put("reasonDistribution", queryForRows("""
                select coalesce(reason_code, 'UNCLASSIFIED') as reason_code, count(1) as count
                from erp_inventory_count_line
                where deleted = 0 and plan_no = ? and variance_qty <> 0
                group by coalesce(reason_code, 'UNCLASSIFIED')
                """, planNo));
        return result;
    }

    public List<Map<String, Object>> listVarianceReasons() {
        return queryForRows("select * from erp_inventory_count_variance_reason where deleted = 0 and enabled = 1 order by reason_code");
    }

    private CountOutcome applyCountResults(String taskNo, Map<String, Object> plan, Map<String, Object> body, int countRound, boolean recount) {
        List<Map<String, Object>> lines = queryForRows("select * from erp_inventory_count_line where deleted = 0 and task_no = ? order by line_no", taskNo);
        Map<String, Object> submitted = submittedLineMap(body, lines, recount);
        boolean needRecount = false;
        boolean hasVariance = false;
        int varianceCount = 0;
        for (Map<String, Object> line : lines) {
            String lineNo = text(line.get("lineNo"), "");
            BigDecimal countedQty = decimal(submitted.get(lineNo), decimal(line.get(recount ? "countedQty" : "bookQty"), BigDecimal.ZERO));
            LineVariance variance = calculateVariance(line, countedQty, plan, recount);
            if (variance.varianceQty().compareTo(BigDecimal.ZERO) != 0) {
                hasVariance = true;
                varianceCount++;
            }
            if (variance.needRecount()) {
                needRecount = true;
            }
            String nextLineStatus = variance.varianceQty().compareTo(BigDecimal.ZERO) == 0
                    ? "no_variance"
                    : variance.needRecount() ? "recount_pending" : "variance_pending";
            jdbcTemplate.update("""
                            update erp_inventory_count_line
                            set counted_qty = coalesce(counted_qty, ?),
                                recount_qty = case when ? = 1 then ? else recount_qty end,
                                variance_qty = ?, variance_rate = ?, variance_amount = ?, line_status = ?,
                                risk_level = ?, need_recount = ?, need_approval = ?, submitted_by = ?, submitted_at = current_timestamp
                            where line_no = ?
                            """,
                    countedQty,
                    recount ? 1 : 0,
                    recount ? countedQty : null,
                    variance.varianceQty(),
                    variance.varianceRate(),
                    variance.varianceAmount(),
                    nextLineStatus,
                    variance.riskLevel(),
                    variance.needRecount() ? 1 : 0,
                    variance.needApproval() ? 1 : 0,
                    operatorName(body),
                    lineNo);
            jdbcTemplate.update("""
                            insert into erp_inventory_count_result
                            (result_no, task_no, line_no, count_round, counted_qty, variance_qty, operator_name, remark, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, 0)
                            """,
                    "CR" + nowNo(),
                    taskNo,
                    lineNo,
                    countRound,
                    countedQty,
                    variance.varianceQty(),
                    operatorName(body),
                    text(body.get("remark"), recount ? "Recount submitted" : "Count submitted"));
        }
        return new CountOutcome(hasVariance, needRecount, varianceCount);
    }

    private LineVariance calculateVariance(Map<String, Object> line, BigDecimal countedQty, Map<String, Object> plan, boolean recount) {
        BigDecimal bookQty = decimal(line.get("bookQty"), BigDecimal.ZERO);
        BigDecimal varianceQty = countedQty.subtract(bookQty);
        BigDecimal varianceRate = bookQty.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : varianceQty.abs().multiply(new BigDecimal("100")).divide(bookQty.abs(), 4, RoundingMode.HALF_UP);
        BigDecimal varianceAmount = varianceQty.multiply(decimal(line.get("unitCost"), BigDecimal.ZERO));
        BigDecimal thresholdQty = decimal(plan.get("recountThresholdQty"), new BigDecimal("5"));
        BigDecimal thresholdRate = decimal(plan.get("recountThresholdRate"), new BigDecimal("5"));
        boolean needRecount = !recount
                && varianceQty.compareTo(BigDecimal.ZERO) != 0
                && (varianceQty.abs().compareTo(thresholdQty) > 0 || varianceRate.compareTo(thresholdRate) > 0);
        boolean needApproval = varianceQty.compareTo(BigDecimal.ZERO) != 0 && !needRecount;
        String riskLevel = needRecount ? "high" : needApproval ? "medium" : "low";
        return new LineVariance(varianceQty, varianceRate, varianceAmount, needRecount, needApproval, riskLevel);
    }

    private Map<String, Object> submittedLineMap(Map<String, Object> body, List<Map<String, Object>> existingLines, boolean recount) {
        Map<String, Object> result = map();
        Object raw = body.get("lines");
        if (raw instanceof List<?> list && !list.isEmpty()) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    String lineNo = text(map.get("lineNo"), "");
                    Object qty = firstNonBlank(map.get(recount ? "recountQty" : "countedQty"), map.get("qty"));
                    if (StringUtils.hasText(lineNo) && qty != null) {
                        result.put(lineNo, qty);
                    }
                }
            }
        }
        if (!result.isEmpty()) {
            return result;
        }
        String mode = text(body.get("varianceMode"), "none");
        BigDecimal varianceQty = decimal(body.get("varianceQty"), BigDecimal.ZERO);
        for (int i = 0; i < existingLines.size(); i++) {
            Map<String, Object> line = existingLines.get(i);
            BigDecimal bookQty = decimal(line.get("bookQty"), BigDecimal.ZERO);
            BigDecimal counted = bookQty;
            if (i == 0) {
                if ("loss".equals(mode)) {
                    counted = bookQty.subtract(varianceQty.compareTo(BigDecimal.ZERO) == 0 ? new BigDecimal("8") : varianceQty.abs()).max(BigDecimal.ZERO);
                } else if ("gain".equals(mode)) {
                    counted = bookQty.add(varianceQty.compareTo(BigDecimal.ZERO) == 0 ? new BigDecimal("6") : varianceQty.abs());
                }
            }
            result.put(text(line.get("lineNo"), ""), counted);
        }
        return result;
    }

    private List<Map<String, Object>> countScopeBalances(Map<String, Object> plan) {
        Query query = new Query("select * from erp_inventory_balance where deleted = 0");
        query.eq("warehouse_code", plan.get("warehouseCode"));
        String scopeType = text(plan.get("scopeType"), "warehouse");
        String scopeValue = text(plan.get("scopeValue"), "");
        if ("location_count".equals(scopeType) && StringUtils.hasText(scopeValue)) {
            query.eq("location_code", scopeValue);
        } else if ("item_count".equals(scopeType) && StringUtils.hasText(scopeValue)) {
            query.eq("item_code", scopeValue);
        } else if ("batch_count".equals(scopeType) && StringUtils.hasText(scopeValue)) {
            query.eq("lot_no", scopeValue);
        }
        query.append(" order by location_code, item_code, lot_no limit 200");
        return queryForRows(query.sql(), query.args());
    }

    private String createCountTask(Map<String, Object> plan, String locationCode, String index, Map<String, Object> body) {
        String taskNo = "CT" + text(plan.get("planNo"), "") + "-" + index;
        if (!exists("select count(1) from erp_inventory_count_task where task_no = ?", taskNo)) {
            jdbcTemplate.update("""
                            insert into erp_inventory_count_task
                            (task_no, plan_no, warehouse_code, warehouse_name, location_code, status, assignee_name, deleted)
                            values (?, ?, ?, ?, ?, 'released', ?, 0)
                            """,
                    taskNo,
                    plan.get("planNo"),
                    plan.get("warehouseCode"),
                    plan.get("warehouseName"),
                    locationCode,
                    text(body.get("assigneeName"), operatorName(body)));
        }
        return taskNo;
    }

    private void createCountLine(Map<String, Object> plan, String taskNo, Map<String, Object> balance) {
        String lineNo = "CL" + text(plan.get("planNo"), "") + "-" + text(balance.get("id"), "");
        if (exists("select count(1) from erp_inventory_count_line where line_no = ?", lineNo)) {
            return;
        }
        BigDecimal bookQty = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
        BigDecimal unitCost = decimal(balance.get("unitCost"), BigDecimal.ZERO);
        jdbcTemplate.update("""
                        insert into erp_inventory_count_line
                        (line_no, task_no, plan_no, inventory_balance_id, item_code, item_name, warehouse_code,
                         warehouse_name, location_code, lot_no, book_qty, unit_cost, line_status, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', 0)
                        """,
                lineNo,
                taskNo,
                plan.get("planNo"),
                balance.get("id"),
                balance.get("itemCode"),
                balance.get("itemName"),
                balance.get("warehouseCode"),
                balance.get("warehouseName"),
                balance.get("locationCode"),
                balance.get("lotNo"),
                bookQty,
                unitCost);
    }

    private List<Map<String, Object>> varianceSources(Map<String, Object> line) {
        List<Map<String, Object>> sources = new ArrayList<>();
        sources.add(source("inventory_count_line", text(line.get("lineNo"), ""), "Book " + line.get("bookQty") + ", variance " + line.get("varianceQty")));
        sources.addAll(queryForRows("""
                select 'inventory_transaction' as type, transaction_type as title, transaction_no as ref_no,
                       concat(source_biz_type, '/', source_biz_no, ' change ', change_qty) as detail
                from erp_inventory_transaction
                where deleted = 0 and item_code = ? and warehouse_code = ? and location_code = ?
                order by transaction_at desc limit 3
                """, line.get("itemCode"), line.get("warehouseCode"), line.get("locationCode")));
        sources.addAll(queryForRows("""
                select 'warehouse_audit' as type, action as title, audit_no as ref_no,
                       concat(biz_type, '/', biz_no, ' by ', coalesce(operator_name, 'unknown')) as detail
                from erp_warehouse_audit_log
                where deleted = 0 and payload_json like ?
                order by created_at desc limit 3
                """, "%" + text(line.get("itemCode"), "") + "%"));
        sources.addAll(queryForRows("""
                select 'inventory_anomaly' as type, title, anomaly_no as ref_no, impact as detail
                from erp_inventory_anomaly
                where deleted = 0 and status <> 'closed' and item_code = ?
                order by updated_at desc limit 2
                """, line.get("itemCode")));
        return sources.stream().map(this::normalizeSource).toList();
    }

    private Map<String, Object> normalizeSource(Map<String, Object> row) {
        Map<String, Object> source = map();
        source.put("type", text(firstNonBlank(row.get("type"), row.get("sourceType")), "source"));
        source.put("title", text(firstNonBlank(row.get("title"), row.get("sourceTitle")), text(row.get("type"), "source")));
        source.put("refNo", text(firstNonBlank(row.get("refNo"), row.get("ref_no")), ""));
        source.put("detail", text(row.get("detail"), ""));
        return source;
    }

    private String suggestedReasonCode(Map<String, Object> line, List<Map<String, Object>> sources) {
        String status = text(line.get("lineStatus"), "");
        if (text(line.get("riskLevel"), "").equals("high")) {
            return "UNPOSTED_DOCUMENT";
        }
        if (sources.stream().anyMatch(source -> text(source.get("type"), "").contains("anomaly"))) {
            return "QUALITY_HOLD";
        }
        BigDecimal variance = decimal(line.get("varianceQty"), BigDecimal.ZERO);
        if (variance.compareTo(BigDecimal.ZERO) < 0 || "recount_pending".equals(status)) {
            return "MISS_SCAN";
        }
        return "WRONG_LOCATION";
    }

    private String riskLevel(Map<String, Object> line) {
        if (bool(line.get("needRecount"), false)) {
            return "high";
        }
        BigDecimal varianceAmount = decimal(line.get("varianceAmount"), BigDecimal.ZERO).abs();
        if (varianceAmount.compareTo(new BigDecimal("500")) >= 0) {
            return "high";
        }
        return decimal(line.get("varianceQty"), BigDecimal.ZERO).compareTo(BigDecimal.ZERO) == 0 ? "low" : "medium";
    }

    private Map<String, Object> findIdempotent(Map<String, Object> body, String bizType, String bizNo, String action) {
        String key = idempotencyKey(body, bizType, bizNo, action);
        if (!StringUtils.hasText(key)) {
            return Map.of();
        }
        Map<String, Object> row = queryOneOrEmpty("""
                select * from erp_warehouse_operation_idempotency
                where deleted = 0 and idempotency_key = ? and status = 'success'
                limit 1
                """, key);
        if (row.isEmpty()) {
            return Map.of();
        }
        return fromJsonMap(text(row.get("resultJson"), "{}"));
    }

    private void rememberIdempotent(Map<String, Object> body, String bizType, String bizNo, String action, Map<String, Object> result) {
        String key = idempotencyKey(body, bizType, bizNo, action);
        if (!StringUtils.hasText(key)) {
            return;
        }
        if (exists("select count(1) from erp_warehouse_operation_idempotency where idempotency_key = ?", key)) {
            jdbcTemplate.update("""
                            update erp_warehouse_operation_idempotency
                            set status = 'success', result_json = ?
                            where idempotency_key = ?
                            """,
                    toJson(result), key);
        } else {
            jdbcTemplate.update("""
                            insert into erp_warehouse_operation_idempotency
                            (idempotency_key, biz_type, biz_no, action_code, status, result_json, deleted)
                            values (?, ?, ?, ?, 'success', ?, 0)
                            """,
                    key, bizType, bizNo, action, toJson(result));
        }
    }

    private String idempotencyKey(Map<String, Object> body, String bizType, String bizNo, String action) {
        String explicit = text(body.get("idempotencyKey"), "");
        if (StringUtils.hasText(explicit)) {
            return explicit;
        }
        return "";
    }

    private void checkWarehousePermission(Map<String, Object> body, String warehouseCode, String action) {
        String userId = text(firstNonBlank(body.get("userId"), body.get("operatorId")), "warehouse-supervisor");
        boolean allowed = exists("""
                select count(1) from erp_warehouse_user_permission
                where deleted = 0 and enabled = 1 and user_id = ?
                  and (warehouse_code = '*' or warehouse_code = ?)
                  and (permission_scope = 'all' or permission_scope = ? or permission_scope = 'write' or permission_scope = 'count')
                """, userId, warehouseCode, action);
        if (!allowed) {
            audit("warehouse_security", userId, "permission_denied", null, "denied", operatorName(body), "Denied " + action + " on " + warehouseCode, body);
            throw new SecurityException("No warehouse permission for " + warehouseCode + " / " + action);
        }
    }

    private void aiAction(String actionType, String requestText, Map<String, Object> request, String summary, String riskLevel, Object response) {
        String actionNo = "AIW" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_warehouse_ai_action_log
                        (action_no, action_type, request_text, request_json, response_summary, response_json, risk_level,
                         source_refs_json, operator_name, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                        """,
                actionNo,
                actionType,
                requestText,
                toJson(request),
                summary,
                toJson(response),
                riskLevel,
                toJson(extractSources(response)),
                operatorName(request));
        for (Map<String, Object> source : extractSources(response)) {
            jdbcTemplate.update("""
                            insert into erp_warehouse_ai_source_ref
                            (action_no, source_type, source_title, source_ref_no, source_detail, deleted)
                            values (?, ?, ?, ?, ?, 0)
                            """,
                    actionNo,
                    source.get("type"),
                    source.get("title"),
                    source.get("refNo"),
                    source.get("detail"));
        }
    }

    private List<Map<String, Object>> extractSources(Object response) {
        if (response instanceof Map<?, ?> map) {
            Object sources = map.get("sources");
            if (sources instanceof List<?> list) {
                List<Map<String, Object>> result = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> source) {
                        Map<String, Object> row = map();
                        for (Map.Entry<?, ?> entry : source.entrySet()) {
                            row.put(Objects.toString(entry.getKey()), entry.getValue());
                        }
                        result.add(normalizeSource(row));
                    }
                }
                return result;
            }
        }
        return List.of();
    }

    private void audit(String bizType, String bizNo, String action, String beforeStatus, String afterStatus,
                       String operatorName, String remark, Map<String, Object> payload) {
        jdbcTemplate.update("""
                        insert into erp_warehouse_audit_log
                        (audit_no, biz_type, biz_no, action, before_status, after_status, operator_id, operator_name, remark, payload_json, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                        """,
                "AUD" + nowNo(),
                bizType,
                bizNo,
                action,
                beforeStatus,
                afterStatus,
                text(firstNonBlank(payload.get("userId"), payload.get("operatorId")), ""),
                operatorName,
                remark,
                toJson(payload));
    }

    private Map<String, Object> require(String table, String column, String value) {
        Map<String, Object> row = queryOneOrEmpty("select * from " + table + " where deleted = 0 and " + column + " = ? limit 1", value);
        if (row.isEmpty()) {
            throw new IllegalArgumentException(table + " not found: " + value);
        }
        return row;
    }

    private String warehouseName(String warehouseCode, String fallback) {
        Map<String, Object> warehouse = queryOneOrEmpty("select warehouse_name from erp_warehouse where deleted = 0 and warehouse_code = ? limit 1", warehouseCode);
        return text(warehouse.get("warehouseName"), fallback);
    }

    private boolean exists(String sql, Object... args) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class, args);
        return count != null && count > 0;
    }

    private BigDecimal sum(String sql, Object... args) {
        BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return value == null ? BigDecimal.ZERO : value;
    }

    private List<Map<String, Object>> queryForRows(String sql, Object... args) {
        return jdbcTemplate.query(sql, (rs, rowNum) -> rowToMap(rs), args);
    }

    private Map<String, Object> queryOne(String sql, Object... args) {
        List<Map<String, Object>> rows = queryForRows(sql, args);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("No data matched query.");
        }
        return rows.get(0);
    }

    private Map<String, Object> queryOneOrEmpty(String sql, Object... args) {
        List<Map<String, Object>> rows = queryForRows(sql, args);
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    private Map<String, Object> rowToMap(ResultSet rs) throws SQLException {
        ResultSetMetaData metaData = rs.getMetaData();
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            String label = metaData.getColumnLabel(i);
            row.put(camel(label), rs.getObject(i));
        }
        return row;
    }

    private Map<String, Object> source(String type, String refNo, String detail) {
        Map<String, Object> source = map();
        source.put("type", type);
        source.put("title", type);
        source.put("refNo", refNo);
        source.put("detail", detail);
        return source;
    }

    private Map<String, Object> fromJsonMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ignored) {
            return "{}";
        }
    }

    private Map<String, Object> map() {
        return new LinkedHashMap<>();
    }

    private String indexOf(int index) {
        return String.format(Locale.ROOT, "%03d", index);
    }

    private int pageSize(Map<String, Object> params) {
        return Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
    }

    private int offset(Map<String, Object> params) {
        return (Math.max(toInt(params.get("pageNo"), 1), 1) - 1) * pageSize(params);
    }

    private String operatorName(Map<String, Object> body) {
        return text(firstNonBlank(body.get("userName"), body.get("operatorName")), "warehouse supervisor");
    }

    private String nowNo() {
        return LocalDateTime.now().format(NO_FORMATTER);
    }

    private static Object firstNonBlank(Object left, Object right) {
        if (left == null || !StringUtils.hasText(Objects.toString(left, ""))) {
            return right;
        }
        return left;
    }

    private static String text(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String text = Objects.toString(value, "").trim();
        return StringUtils.hasText(text) ? text : defaultValue;
    }

    private static int toInt(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.intValue();
        }
        try {
            return Integer.parseInt(Objects.toString(value));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static BigDecimal decimal(Object value, BigDecimal defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        try {
            return new BigDecimal(Objects.toString(value));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static boolean bool(Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = Objects.toString(value).toLowerCase(Locale.ROOT);
        return "true".equals(text) || "1".equals(text) || "yes".equals(text);
    }

    private static String camel(String value) {
        StringBuilder builder = new StringBuilder();
        boolean upperNext = false;
        for (char ch : value.toCharArray()) {
            if (ch == '_') {
                upperNext = true;
            } else if (upperNext) {
                builder.append(Character.toUpperCase(ch));
                upperNext = false;
            } else {
                builder.append(Character.toLowerCase(ch));
            }
        }
        return builder.toString();
    }

    private record CountOutcome(boolean hasVariance, boolean needRecount, int varianceCount) {
    }

    private record LineVariance(BigDecimal varianceQty, BigDecimal varianceRate, BigDecimal varianceAmount,
                                boolean needRecount, boolean needApproval, String riskLevel) {
    }

    private static final class Query {
        private final StringBuilder sql;
        private final List<Object> args = new ArrayList<>();

        private Query(String sql) {
            this.sql = new StringBuilder(sql);
        }

        private void eq(String column, Object value) {
            if (value != null && StringUtils.hasText(Objects.toString(value))) {
                sql.append(" and ").append(column).append(" = ?");
                args.add(value);
            }
        }

        private void append(String value) {
            sql.append(value);
        }

        private void add(Object... values) {
            args.addAll(List.of(values));
        }

        private String sql() {
            return sql.toString();
        }

        private Object[] args() {
            return args.toArray();
        }
    }
}
