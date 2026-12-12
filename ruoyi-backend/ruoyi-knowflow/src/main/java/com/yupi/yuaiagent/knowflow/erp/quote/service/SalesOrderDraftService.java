package com.yupi.yuaiagent.knowflow.erp.quote.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningOrder;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningOrderMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAuditLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrder;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrderLine;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpSalesOrderLineMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpSalesOrderMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.PushToOrderPoolResult;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.SalesOrderDraftOverview;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class SalesOrderDraftService {

    private final ErpSalesOrderMapper salesOrderMapper;
    private final ErpSalesOrderLineMapper salesOrderLineMapper;
    private final ErpQuoteAuditLogMapper auditLogMapper;
    private final PlanningOrderMapper planningOrderMapper;

    public SalesOrderDraftService(ErpSalesOrderMapper salesOrderMapper,
                                  ErpSalesOrderLineMapper salesOrderLineMapper,
                                  ErpQuoteAuditLogMapper auditLogMapper,
                                  PlanningOrderMapper planningOrderMapper) {
        this.salesOrderMapper = salesOrderMapper;
        this.salesOrderLineMapper = salesOrderLineMapper;
        this.auditLogMapper = auditLogMapper;
        this.planningOrderMapper = planningOrderMapper;
    }

    public List<ErpSalesOrder> listDrafts(String keyword, String status, Long quoteId, Long customerId) {
        LambdaQueryWrapper<ErpSalesOrder> wrapper = new LambdaQueryWrapper<ErpSalesOrder>()
                .in(ErpSalesOrder::getOrderStatus, List.of("draft", "confirmed", "pushed_to_pool", "cancelled"))
                .orderByDesc(ErpSalesOrder::getCreatedAt);
        if (StringUtils.hasText(status)) {
            wrapper.eq(ErpSalesOrder::getOrderStatus, status);
        }
        if (quoteId != null) {
            wrapper.eq(ErpSalesOrder::getQuoteId, quoteId);
        }
        if (customerId != null) {
            wrapper.eq(ErpSalesOrder::getCustomerId, customerId);
        }
        List<ErpSalesOrder> orders = salesOrderMapper.selectList(wrapper);
        if (!StringUtils.hasText(keyword)) {
            return orders;
        }
        String normalized = keyword.trim().toLowerCase();
        return orders.stream()
                .filter(order -> contains(order.getSalesOrderNo(), normalized)
                        || contains(order.getCustomerName(), normalized)
                        || contains(String.valueOf(order.getQuoteId()), normalized))
                .toList();
    }

    public SalesOrderDraftOverview getDraft(Long id) {
        ErpSalesOrder order = requireDraft(id);
        return overview(order);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public SalesOrderDraftOverview confirm(Long id, Map<String, Object> body) {
        ErpSalesOrder order = requireDraft(id);
        if (!"draft".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only draft sales orders can be confirmed");
        }
        Object before = order.getOrderStatus();
        order.setOrderStatus("confirmed");
        order.setUpdatedAt(LocalDateTime.now());
        salesOrderMapper.updateById(order);
        writeAudit(order, "confirm_sales_order_draft", before, order.getOrderStatus(), body);
        return overview(order);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public PushToOrderPoolResult pushToOrderPool(Long id, Map<String, Object> body) {
        ErpSalesOrder order = requireDraft(id);
        if ("pushed_to_pool".equals(order.getOrderStatus())) {
            List<PlanningOrder> existing = planningOrders(order.getId());
            return new PushToOrderPoolResult(overview(order), existing, 0, "Sales order draft has already been pushed to the order pool");
        }
        if (!"confirmed".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales order draft must be confirmed before pushing to order pool");
        }
        List<ErpSalesOrderLine> lines = lines(order.getId());
        if (lines.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales order draft has no lines");
        }
        List<PlanningOrder> created = new ArrayList<>();
        for (ErpSalesOrderLine line : lines) {
            validateLineForPlanning(line);
            PlanningOrder existing = planningOrderMapper.selectOne(new LambdaQueryWrapper<PlanningOrder>()
                    .eq(PlanningOrder::getSourceType, "sales_order_draft")
                    .eq(PlanningOrder::getSourceLineId, line.getId())
                    .last("limit 1"));
            if (existing != null) {
                continue;
            }
            PlanningOrder planningOrder = toPlanningOrder(order, line, body);
            planningOrderMapper.insert(planningOrder);
            created.add(planningOrder);
        }
        order.setOrderStatus("pushed_to_pool");
        order.setUpdatedAt(LocalDateTime.now());
        salesOrderMapper.updateById(order);
        writeAudit(order, "push_sales_order_draft_to_order_pool", null, created, body);
        return new PushToOrderPoolResult(overview(order), created, created.size(), "Pushed " + created.size() + " planning orders");
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public SalesOrderDraftOverview cancel(Long id, Map<String, Object> body) {
        ErpSalesOrder order = requireDraft(id);
        if ("pushed_to_pool".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pushed sales order drafts cannot be cancelled here");
        }
        Object before = order.getOrderStatus();
        order.setOrderStatus("cancelled");
        order.setUpdatedAt(LocalDateTime.now());
        salesOrderMapper.updateById(order);
        writeAudit(order, "cancel_sales_order_draft", before, order.getOrderStatus(), body);
        return overview(order);
    }

    private SalesOrderDraftOverview overview(ErpSalesOrder order) {
        return new SalesOrderDraftOverview(
                order,
                lines(order.getId()),
                auditLogs(order.getQuoteId()),
                planningOrders(order.getId())
        );
    }

    private ErpSalesOrder requireDraft(Long id) {
        ErpSalesOrder order = salesOrderMapper.selectById(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sales order draft not found");
        }
        return order;
    }

    private List<ErpSalesOrderLine> lines(Long orderId) {
        return salesOrderLineMapper.selectList(new LambdaQueryWrapper<ErpSalesOrderLine>()
                .eq(ErpSalesOrderLine::getSalesOrderId, orderId)
                .orderByAsc(ErpSalesOrderLine::getLineNo));
    }

    private List<ErpQuoteAuditLog> auditLogs(Long quoteId) {
        if (quoteId == null) {
            return List.of();
        }
        return auditLogMapper.selectList(new LambdaQueryWrapper<ErpQuoteAuditLog>()
                .eq(ErpQuoteAuditLog::getQuoteId, quoteId)
                .in(ErpQuoteAuditLog::getAction, List.of(
                        "accept_quote",
                        "create_sales_order_draft",
                        "confirm_sales_order_draft",
                        "push_sales_order_draft_to_order_pool",
                        "cancel_sales_order_draft"))
                .orderByDesc(ErpQuoteAuditLog::getCreatedAt));
    }

    private List<PlanningOrder> planningOrders(Long orderId) {
        return planningOrderMapper.selectList(new LambdaQueryWrapper<PlanningOrder>()
                .eq(PlanningOrder::getSourceType, "sales_order_draft")
                .eq(PlanningOrder::getSourceId, orderId)
                .orderByAsc(PlanningOrder::getOrderNo));
    }

    private PlanningOrder toPlanningOrder(ErpSalesOrder order, ErpSalesOrderLine line, Map<String, Object> body) {
        PlanningOrder planningOrder = new PlanningOrder();
        planningOrder.setOrderNo(order.getSalesOrderNo() + "-" + String.format("%02d", Objects.requireNonNullElse(line.getLineNo(), 1)));
        planningOrder.setCustomer(order.getCustomerName());
        planningOrder.setProductCode(line.getProductCode());
        planningOrder.setProductName(line.getProductName());
        planningOrder.setQty(quantityText(line.getQuantity(), line.getUnit()));
        planningOrder.setDueDate(line.getRequiredDeliveryDate() == null ? null : line.getRequiredDeliveryDate().toString());
        planningOrder.setPriority(text(body.get("priority"), "普通"));
        planningOrder.setWorkshop(text(body.get("workshop"), null));
        planningOrder.setReadiness("待齐套检查");
        planningOrder.setRisk("销售订单草稿推入，等待排产齐套检查");
        planningOrder.setRisksJson("[]");
        planningOrder.setStatus("pending");
        planningOrder.setSourceType("sales_order_draft");
        planningOrder.setSourceId(order.getId());
        planningOrder.setSourceLineId(line.getId());
        planningOrder.setSourceNo(order.getSalesOrderNo());
        return planningOrder;
    }

    private void validateLineForPlanning(ErpSalesOrderLine line) {
        if (!StringUtils.hasText(line.getProductCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales order draft line " + line.getLineNo() + " has no product code");
        }
        if (line.getQuantity() == null || line.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sales order draft line " + line.getLineNo() + " has invalid quantity");
        }
    }

    private String quantityText(BigDecimal quantity, String unit) {
        String amount = quantity == null ? "0" : quantity.stripTrailingZeros().toPlainString();
        return StringUtils.hasText(unit) ? amount + " " + unit : amount;
    }

    private void writeAudit(ErpSalesOrder order, String action, Object before, Object after, Map<String, Object> body) {
        ErpQuoteAuditLog auditLog = new ErpQuoteAuditLog();
        auditLog.setQuoteId(order.getQuoteId());
        auditLog.setAction(action);
        auditLog.setBeforeText(before == null ? null : String.valueOf(before));
        auditLog.setAfterText(after == null ? null : String.valueOf(after));
        auditLog.setOperatorName(text(body == null ? null : body.get("operatorName"), "sales"));
        auditLog.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(auditLog);
    }

    private boolean contains(String source, String keyword) {
        return StringUtils.hasText(source) && source.toLowerCase().contains(keyword);
    }

    private String text(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value).trim();
        return StringUtils.hasText(text) ? text : fallback;
    }
}
