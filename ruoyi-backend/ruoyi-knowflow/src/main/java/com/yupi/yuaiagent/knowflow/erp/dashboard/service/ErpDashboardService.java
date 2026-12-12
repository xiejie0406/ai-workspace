package com.yupi.yuaiagent.knowflow.erp.dashboard.service;

import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.DashboardMetric;
import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.ErpDashboardOverview;
import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.RecentAiTask;
import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.RecentBusinessDoc;
import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.TodoItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ErpDashboardService {

    private static final int RECENT_LIMIT = 8;

    private final JdbcTemplate jdbcTemplate;

    public ErpDashboardService(@Qualifier("erpDataSource") DataSource erpDataSource) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
    }

    public ErpDashboardOverview overview() {
        return new ErpDashboardOverview(
                buildMetrics(),
                buildTodoItems(),
                recentAiTasks(),
                recentBusinessDocs(),
                LocalDateTime.now()
        );
    }

    private List<DashboardMetric> buildMetrics() {
        return List.of(
                metric("products", "商品数", countProducts(), "条", "可用商品主数据", "normal",
                        "/knowflow/erp/products", Map.of()),
                metric("customers", "客户数", safeCount("select count(*) from erp_customer where coalesce(deleted, 0) = 0"),
                        "家", "ERP 客户档案", "normal", "/knowflow/erp/customers", Map.of()),
                metric("quoteDrafts", "报价草稿", countQuoteDrafts(), "张", "草稿 / RFQ 已上传 / 已解析", "warning",
                        "/knowflow/erp/quotes", Map.of("status", "draft")),
                metric("pendingOrders", "待排订单", safeCount("select count(*) from erp_planning_order where status = 'pending'"),
                        "单", "订单池待排产", "warning", "/knowflow/erp/planning", Map.of("status", "pending")),
                metric("inventoryAnomalies", "库存异常", countInventoryAnomalies(), "项", "库存异常与补货建议", "danger",
                        "/knowflow/erp/warehouse", Map.of("tab", "anomalies")),
                metric("failedAiTasks", "AI 失败任务", countFailedAiTasks(), "个", "最近 7 天失败 / 解析失败", "danger",
                        "/knowflow/erp/ai-tasks/failures", Map.of())
        );
    }

    private DashboardMetric metric(String key, String label, long value, String unit, String hint,
                                   String level, String targetPath, Map<String, String> targetQuery) {
        return new DashboardMetric(key, label, value, unit, hint, level, targetPath, targetQuery);
    }

    private List<TodoItem> buildTodoItems() {
        return List.of(
                new TodoItem("productImportConfirm", "商品导入待确认", "商品", countProductImportPendingConfirm(),
                        "high", "校验完成后仍需要人工确认或写入", "/knowflow/erp-ai/item",
                        Map.of("status", "confirm")),
                new TodoItem("quoteUnmatched", "报价未匹配", "报价", countQuoteUnmatched(),
                        "high", "RFQ 明细仍有未匹配 ERP 商品", "/knowflow/erp/quotes",
                        Map.of("status", "demand_parsed", "filter", "unmatched")),
                new TodoItem("lowMarginApproval", "低毛利待审批", "报价", countLowMarginApproval(),
                        "medium", "低毛利、阻断风险或待审批报价", "/knowflow/erp/quotes",
                        Map.of("status", "pending_approval")),
                new TodoItem("orderMissingData", "订单缺资料", "排产", countOrdersMissingData(),
                        "medium", "BOM、工艺或齐套资料未满足排产条件", "/knowflow/erp/planning",
                        Map.of("readiness", "blocked")),
                new TodoItem("inventoryShortage", "库存不足", "仓库", countInventoryShortage(),
                        "high", "补货建议或缺料类库存异常仍未处理", "/knowflow/erp/warehouse",
                        Map.of("tab", "anomalies", "type", "shortage"))
        );
    }

    private long countProducts() {
        return safeCount("select count(*) from product where coalesce(deleted, 0) = 0");
    }

    private long countQuoteDrafts() {
        return safeCount("""
                select count(*)
                from erp_quote
                where coalesce(deleted, 0) = 0
                  and quote_status in ('draft', 'rfq_uploaded', 'demand_parsed')
                """);
    }

    private long countInventoryAnomalies() {
        long anomalies = safeCount("""
                select count(*)
                from erp_inventory_anomaly
                where coalesce(deleted, 0) = 0
                  and status in ('open', 'assigned', 'processing')
                """);
        if (anomalies > 0) {
            return anomalies;
        }
        return countInventoryShortage();
    }

    private long countFailedAiTasks() {
        return safeCount("""
                select count(*)
                from product_import_task
                where status in ('failed', 'parse_failed', 'import_failed')
                  and created_at >= date_sub(now(), interval 7 day)
                """)
                + safeCount("""
                select count(*)
                from product_parser_job
                where job_status in ('failed', 'parse_failed')
                  and created_at >= date_sub(now(), interval 7 day)
                """)
                + safeCount("""
                select count(*)
                from erp_quote_parse_job
                where job_status in ('failed', 'parse_failed')
                  and created_at >= date_sub(now(), interval 7 day)
                """);
    }

    private long countProductImportPendingConfirm() {
        return safeCount("""
                select count(*)
                from product_import_task
                where status in ('validated', 'confirmed')
                   or current_step = 'confirm'
                """);
    }

    private long countQuoteUnmatched() {
        return safeCount("""
                select count(distinct q.id)
                from erp_quote q
                join erp_quote_line l on l.quote_id = q.id
                where coalesce(q.deleted, 0) = 0
                  and l.match_status in ('unmatched', 'need_product')
                """);
    }

    private long countLowMarginApproval() {
        return safeCount("""
                select count(*)
                from erp_quote
                where coalesce(deleted, 0) = 0
                  and (
                    quote_status = 'pending_approval'
                    or risk_level in ('high', 'danger', 'blocked')
                    or (target_margin is not null and avg_margin_rate < target_margin)
                  )
                """);
    }

    private long countOrdersMissingData() {
        return safeCount("""
                select count(*)
                from erp_planning_order
                where status = 'pending'
                  and (
                    readiness in ('阻塞', '有风险', '缺资料')
                    or risk like '%BOM%'
                    or risk like '%工艺%'
                    or risks_json like '%bom%'
                    or risks_json like '%routing%'
                  )
                """);
    }

    private long countInventoryShortage() {
        long replenishment = safeCount("""
                select count(*)
                from erp_replenishment_suggestion
                where coalesce(deleted, 0) = 0
                  and status in ('open', 'assigned', 'processing')
                  and available_qty < safety_stock
                """);
        long anomalyShortage = safeCount("""
                select count(*)
                from erp_inventory_anomaly
                where coalesce(deleted, 0) = 0
                  and status in ('open', 'assigned', 'processing')
                  and anomaly_type in ('shortage', 'low_stock')
                """);
        return replenishment + anomalyShortage;
    }

    private List<RecentAiTask> recentAiTasks() {
        List<RecentAiTask> tasks = new ArrayList<>();
        tasks.addAll(safeQuery("""
                select cast(id as char) as id, task_no, '商品导入' as task_type, status,
                       coalesce(imported_count, valid_rows, 0) as success_count,
                       coalesce(failed_count, error_rows, 0) as failed_count,
                       '商品导入任务' as target_type, task_no as target_no,
                       error_message as failure_reason, updated_at
                from product_import_task
                order by updated_at desc
                limit ?
                """, recentAiTaskMapper("/knowflow/erp-ai/item", "taskId"), RECENT_LIMIT));
        tasks.addAll(safeQuery("""
                select concat('parser-', id) as id, concat('PPJ', id) as task_no, '商品解析' as task_type,
                       job_status as status, coalesce(extracted_count, 0) as success_count,
                       coalesce(error_count, 0) as failed_count, '商品解析任务' as target_type,
                       cast(task_id as char) as target_no, failure_message as failure_reason, created_at as updated_at
                from product_parser_job
                order by created_at desc
                limit ?
                """, recentAiTaskMapper("/knowflow/erp-ai/item", "taskId"), RECENT_LIMIT));
        tasks.addAll(safeQuery("""
                select concat('quote-parse-', id) as id, concat('QPJ', id) as task_no, 'RFQ 解析' as task_type,
                       job_status as status,
                       case when job_status in ('succeeded', 'parsed', 'completed') then 1 else 0 end as success_count,
                       case when job_status in ('failed', 'parse_failed') then 1 else 0 end as failed_count,
                       '报价单' as target_type, cast(quote_id as char) as target_no,
                       error_message as failure_reason, created_at as updated_at
                from erp_quote_parse_job
                order by created_at desc
                limit ?
                """, recentAiTaskMapper("/knowflow/erp/quotes", "quoteId"), RECENT_LIMIT));
        return tasks.stream()
                .sorted(Comparator.comparing(RecentAiTask::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .toList();
    }

    private RowMapper<RecentAiTask> recentAiTaskMapper(String targetPath, String queryKey) {
        return (rs, rowNum) -> {
            String targetNo = stringValue(rs, "target_no");
            String status = stringValue(rs, "status");
            return new RecentAiTask(
                    stringValue(rs, "id"),
                    stringValue(rs, "task_no"),
                    stringValue(rs, "task_type"),
                    status,
                    aiStatusLabel(status),
                    longValue(rs, "success_count"),
                    longValue(rs, "failed_count"),
                    stringValue(rs, "target_type"),
                    targetNo,
                    targetPath,
                    targetNo == null ? Map.of() : Map.of(queryKey, targetNo),
                    stringValue(rs, "failure_reason"),
                    timeValue(rs, "updated_at")
            );
        };
    }

    private List<RecentBusinessDoc> recentBusinessDocs() {
        List<RecentBusinessDoc> docs = new ArrayList<>();
        docs.addAll(safeQuery("""
                select cast(id as char) as id, quote_no as doc_no, '报价单' as doc_type,
                       quote_title as title, customer_name, quote_status as status,
                       total_amount as amount, updated_at
                from erp_quote
                where coalesce(deleted, 0) = 0
                order by updated_at desc
                limit ?
                """, businessDocMapper("/knowflow/erp/quotes", "quoteId"), RECENT_LIMIT));
        docs.addAll(safeQuery("""
                select cast(id as char) as id, sales_order_no as doc_no, '销售订单草稿' as doc_type,
                       concat('销售订单 ', sales_order_no) as title, customer_name, order_status as status,
                       total_amount as amount, updated_at
                from erp_sales_order
                order by updated_at desc
                limit ?
                """, businessDocMapper("/knowflow/erp/sales-order-drafts", "salesOrderNo"), RECENT_LIMIT));
        docs.addAll(safeQuery("""
                select cast(id as char) as id, order_no as doc_no, '订单池' as doc_type,
                       product_name as title, customer as customer_name, status,
                       null as amount, updated_at
                from erp_planning_order
                order by updated_at desc
                limit ?
                """, businessDocMapper("/knowflow/erp/planning", "orderNo"), RECENT_LIMIT));
        return docs.stream()
                .sorted(Comparator.comparing(RecentBusinessDoc::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .toList();
    }

    private RowMapper<RecentBusinessDoc> businessDocMapper(String targetPath, String queryKey) {
        return (rs, rowNum) -> {
            String docNo = stringValue(rs, "doc_no");
            String status = stringValue(rs, "status");
            return new RecentBusinessDoc(
                    stringValue(rs, "id"),
                    docNo,
                    stringValue(rs, "doc_type"),
                    stringValue(rs, "title"),
                    stringValue(rs, "customer_name"),
                    status,
                    businessStatusLabel(status),
                    bigDecimalValue(rs, "amount"),
                    targetPath,
                    docNo == null ? Map.of() : Map.of(queryKey, docNo),
                    timeValue(rs, "updated_at")
            );
        };
    }

    private long safeCount(String sql, Object... args) {
        try {
            Long count = jdbcTemplate.queryForObject(sql, Long.class, args);
            return count == null ? 0 : count;
        } catch (DataAccessException e) {
            log.debug("ERP dashboard count skipped: {}", e.getMessage());
            return 0;
        }
    }

    private <T> List<T> safeQuery(String sql, RowMapper<T> mapper, Object... args) {
        try {
            return jdbcTemplate.query(sql, mapper, args);
        } catch (DataAccessException e) {
            log.debug("ERP dashboard query skipped: {}", e.getMessage());
            return List.of();
        }
    }

    private String stringValue(ResultSet rs, String column) {
        try {
            return rs.getString(column);
        } catch (Exception e) {
            return null;
        }
    }

    private long longValue(ResultSet rs, String column) {
        try {
            return rs.getLong(column);
        } catch (Exception e) {
            return 0;
        }
    }

    private BigDecimal bigDecimalValue(ResultSet rs, String column) {
        try {
            return rs.getBigDecimal(column);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime timeValue(ResultSet rs, String column) {
        try {
            Timestamp timestamp = rs.getTimestamp(column);
            return timestamp == null ? null : timestamp.toLocalDateTime();
        } catch (Exception e) {
            return null;
        }
    }

    private String aiStatusLabel(String status) {
        return switch (String.valueOf(status)) {
            case "imported", "succeeded", "parsed", "completed" -> "成功";
            case "failed", "parse_failed", "import_failed" -> "失败";
            case "confirmed", "manual_review" -> "待确认";
            case "parsing", "running", "validating", "pending" -> "处理中";
            default -> status == null ? "未知" : status;
        };
    }

    private String businessStatusLabel(String status) {
        return switch (String.valueOf(status)) {
            case "draft" -> "草稿";
            case "rfq_uploaded" -> "RFQ 已上传";
            case "demand_parsed" -> "已解析";
            case "product_matched" -> "已匹配";
            case "priced" -> "已计价";
            case "pending_approval" -> "待审批";
            case "approved" -> "已审批";
            case "sent" -> "已发送";
            case "accepted" -> "已接受";
            case "pending" -> "待排";
            case "scheduled" -> "已排产";
            default -> status == null ? "未知" : status;
        };
    }
}
