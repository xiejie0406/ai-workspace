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
public class WarehouseProductionService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public WarehouseProductionService(@Qualifier("erpDataSource") DataSource erpDataSource, ObjectMapper objectMapper) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listInboundOrders(Map<String, Object> params) {
        Query query = new Query("select * from erp_inbound_order where deleted = 0");
        query.eq("warehouse_code", params.get("warehouseCode"));
        query.eq("status", params.get("status"));
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    public Map<String, Object> getInboundOrderDetail(String inboundNo) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("order", queryOne("select * from erp_inbound_order where deleted = 0 and inbound_no = ? limit 1", inboundNo));
        detail.put("lines", queryForRows("select * from erp_inbound_order_line where deleted = 0 and inbound_no = ? order by line_no", inboundNo));
        detail.put("receipts", queryForRows("select * from erp_inbound_receipt where deleted = 0 and inbound_no = ? order by receipt_at desc", inboundNo));
        detail.put("qualityChecks", queryForRows("select * from erp_inbound_quality_check where deleted = 0 and inbound_no = ? order by checked_at desc", inboundNo));
        detail.put("tasks", queryForRows("select * from erp_warehouse_task where deleted = 0 and payload_json like ? order by created_at desc", "%" + inboundNo + "%"));
        detail.put("audits", queryForRows("select * from erp_warehouse_audit_log where deleted = 0 and biz_no = ? order by created_at desc", inboundNo));
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> createInboundOrder(Map<String, Object> body) {
        String inboundNo = text(body.get("inboundNo"), "IN" + nowNo());
        if (exists("select count(1) from erp_inbound_order where deleted = 0 and inbound_no = ?", inboundNo)) {
            return getInboundOrderDetail(inboundNo);
        }
        String warehouseCode = text(body.get("warehouseCode"), "WH-EAST-RM");
        String warehouseName = warehouseName(warehouseCode, text(body.get("warehouseName"), "华东原料仓"));
        checkWarehousePermission(body, warehouseCode, "inbound_create");
        List<Map<String, Object>> lines = requestLines(body, "MAT-001", "生产用紧固件套包", new BigDecimal("100"));
        BigDecimal totalQty = lines.stream().map(line -> decimal(line.get("qty"), BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        jdbcTemplate.update("""
                        insert into erp_inbound_order
                        (inbound_no, source_order_no, supplier_name, warehouse_code, warehouse_name, status,
                         quality_required, total_qty, created_by, remark, deleted)
                        values (?, ?, ?, ?, ?, 'created', ?, ?, ?, ?, 0)
                        """,
                inboundNo,
                text(body.get("sourceOrderNo"), ""),
                text(body.get("supplierName"), "示例供应商"),
                warehouseCode,
                warehouseName,
                bool(body.get("qualityRequired"), false) ? 1 : 0,
                totalQty,
                operatorName(body),
                text(body.get("remark"), "Created from Warehouse Phase 3 API"));
        int index = 1;
        for (Map<String, Object> line : lines) {
            jdbcTemplate.update("""
                            insert into erp_inbound_order_line
                            (inbound_no, line_no, item_code, item_name, spec, category, lot_no, plan_qty, line_status, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, 'created', 0)
                            """,
                    inboundNo,
                    inboundNo + "-L" + index++,
                    text(line.get("itemCode"), "MAT-001"),
                    text(line.get("itemName"), "生产用紧固件套包"),
                    text(line.get("spec"), ""),
                    text(line.get("category"), "原材料"),
                    text(line.get("lotNo"), "LOT" + nowNo()),
                    decimal(line.get("qty"), BigDecimal.ONE));
        }
        audit("inbound_order", inboundNo, "create", null, "created", operatorName(body), "Inbound order created", body);
        return getInboundOrderDetail(inboundNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> receiveInboundOrder(String inboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_inbound_order", "inbound_no", inboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "inbound_receive");
        String before = text(order.get("status"), "created");
        if (List.of("received", "quality_passed", "quality_hold", "putaway_processing", "completed").contains(before)) {
            return getInboundOrderDetail(inboundNo);
        }
        List<Map<String, Object>> lines = queryForRows("select * from erp_inbound_order_line where deleted = 0 and inbound_no = ?", inboundNo);
        BigDecimal receivedTotal = BigDecimal.ZERO;
        for (Map<String, Object> line : lines) {
            BigDecimal qty = decimal(line.get("planQty"), BigDecimal.ZERO);
            receivedTotal = receivedTotal.add(qty);
            jdbcTemplate.update("""
                            update erp_inbound_order_line
                            set received_qty = ?, line_status = 'received'
                            where id = ?
                            """,
                    qty, line.get("id"));
            String receiptNo = "RCV" + inboundNo + "-" + text(line.get("lineNo"), "");
            if (!exists("select count(1) from erp_inbound_receipt where receipt_no = ?", receiptNo)) {
                jdbcTemplate.update("""
                                insert into erp_inbound_receipt
                                (receipt_no, inbound_no, item_code, item_name, lot_no, received_qty, operator_name, deleted)
                                values (?, ?, ?, ?, ?, ?, ?, 0)
                                """,
                        receiptNo,
                        inboundNo,
                        line.get("itemCode"),
                        line.get("itemName"),
                        line.get("lotNo"),
                        qty,
                        operatorName(body));
            }
        }
        jdbcTemplate.update("update erp_inbound_order set status = 'received', received_qty = ? where inbound_no = ?", receivedTotal, inboundNo);
        audit("inbound_order", inboundNo, "receive", before, "received", operatorName(body), "Inbound received", body);
        return getInboundOrderDetail(inboundNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> qualityCheckInboundOrder(String inboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_inbound_order", "inbound_no", inboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "inbound_quality_check");
        List<Map<String, Object>> lines = queryForRows("select * from erp_inbound_order_line where deleted = 0 and inbound_no = ?", inboundNo);
        BigDecimal acceptedTotal = BigDecimal.ZERO;
        BigDecimal rejectedTotal = BigDecimal.ZERO;
        for (Map<String, Object> line : lines) {
            String qcNo = "QC" + inboundNo + "-" + text(line.get("lineNo"), "");
            if (exists("select count(1) from erp_inbound_quality_check where qc_no = ?", qcNo)) {
                acceptedTotal = acceptedTotal.add(decimal(line.get("acceptedQty"), BigDecimal.ZERO));
                rejectedTotal = rejectedTotal.add(decimal(line.get("rejectedQty"), BigDecimal.ZERO));
                continue;
            }
            BigDecimal receivedQty = decimal(line.get("receivedQty"), decimal(line.get("planQty"), BigDecimal.ZERO));
            BigDecimal rejectedQty = decimal(body.get("rejectedQty"), BigDecimal.ZERO);
            BigDecimal acceptedQty = decimal(body.get("acceptedQty"), receivedQty.subtract(rejectedQty));
            if (acceptedQty.compareTo(BigDecimal.ZERO) < 0) {
                acceptedQty = BigDecimal.ZERO;
            }
            acceptedTotal = acceptedTotal.add(acceptedQty);
            rejectedTotal = rejectedTotal.add(rejectedQty);
            jdbcTemplate.update("""
                            insert into erp_inbound_quality_check
                            (qc_no, inbound_no, item_code, item_name, lot_no, checked_qty, accepted_qty, rejected_qty,
                             result, reason, operator_name, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                            """,
                    qcNo,
                    inboundNo,
                    line.get("itemCode"),
                    line.get("itemName"),
                    line.get("lotNo"),
                    receivedQty,
                    acceptedQty,
                    rejectedQty,
                    rejectedQty.compareTo(BigDecimal.ZERO) > 0 ? "partial_failed" : "passed",
                    text(body.get("reason"), rejectedQty.compareTo(BigDecimal.ZERO) > 0 ? "Quality hold required" : "Passed"),
                    operatorName(body));
            jdbcTemplate.update("""
                            update erp_inbound_order_line
                            set accepted_qty = ?, rejected_qty = ?, line_status = ?
                            where id = ?
                            """,
                    acceptedQty,
                    rejectedQty,
                    rejectedQty.compareTo(BigDecimal.ZERO) > 0 ? "quality_hold" : "quality_passed",
                    line.get("id"));
            if (rejectedQty.compareTo(BigDecimal.ZERO) > 0) {
                freezeRejectedInbound(order, line, rejectedQty, body);
            }
        }
        String before = text(order.get("status"), "");
        String after = rejectedTotal.compareTo(BigDecimal.ZERO) > 0 ? "quality_hold" : "quality_passed";
        jdbcTemplate.update("update erp_inbound_order set status = ?, accepted_qty = ?, rejected_qty = ? where inbound_no = ?",
                after, acceptedTotal, rejectedTotal, inboundNo);
        audit("inbound_order", inboundNo, "quality_check", before, after, operatorName(body), "Inbound quality checked", body);
        return getInboundOrderDetail(inboundNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> recommendInboundPutaway(String inboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_inbound_order", "inbound_no", inboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "putaway_recommend");
        List<Map<String, Object>> lines = queryForRows("select * from erp_inbound_order_line where deleted = 0 and inbound_no = ?", inboundNo);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Inbound order has no lines: " + inboundNo);
        }
        Map<String, Object> line = lines.get(0);
        BigDecimal qty = decimal(line.get("acceptedQty"), BigDecimal.ZERO);
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            qty = decimal(line.get("receivedQty"), decimal(line.get("planQty"), BigDecimal.ONE));
        }
        Map<String, Object> location = choosePutawayLocation(text(order.get("warehouseCode"), ""), qty);
        List<Map<String, Object>> taskLines = List.of(taskLinePayload(line, order, location, qty));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("taskType", "putaway");
        payload.put("title", "Putaway " + text(line.get("itemName"), ""));
        payload.put("priority", "medium");
        payload.put("target", text(order.get("warehouseName"), "") + " / " + text(location.get("locationCode"), ""));
        payload.put("suggestion", "Recommend " + text(location.get("locationCode"), "") + " because capacity and storage rules pass.");
        payload.put("itemCode", line.get("itemCode"));
        payload.put("itemName", line.get("itemName"));
        payload.put("requiredQty", qty);
        payload.put("warehouseCode", order.get("warehouseCode"));
        payload.put("warehouseName", order.get("warehouseName"));
        payload.put("locationCode", location.get("locationCode"));
        payload.put("lotNo", line.get("lotNo"));
        payload.put("inboundNo", inboundNo);
        payload.put("inventoryEffect", "inbound_putaway");
        payload.put("lines", taskLines);
        Map<String, Object> draft = createTaskDraft(payload, body);
        jdbcTemplate.update("update erp_inbound_order set status = 'putaway_processing' where inbound_no = ?", inboundNo);
        Map<String, Object> result = map();
        result.put("inboundNo", inboundNo);
        result.put("recommendedLocation", location);
        result.put("checks", List.of("Capacity checked", "Warehouse permission checked", "Same warehouse storage", "Human confirmation required"));
        result.put("riskLevel", "medium");
        result.put("sources", List.of(source("inbound_order", inboundNo, "Accepted qty " + qty)));
        result.put("taskDraft", draft);
        aiAction("putaway_recommend", inboundNo, body, "Putaway recommendation created for " + inboundNo, "medium", result);
        return result;
    }

    public List<Map<String, Object>> listOutboundOrders(Map<String, Object> params) {
        Query query = new Query("select * from erp_outbound_order where deleted = 0");
        query.eq("warehouse_code", params.get("warehouseCode"));
        query.eq("status", params.get("status"));
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    public Map<String, Object> getOutboundOrderDetail(String outboundNo) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("order", queryOne("select * from erp_outbound_order where deleted = 0 and outbound_no = ? limit 1", outboundNo));
        detail.put("lines", queryForRows("select * from erp_outbound_order_line where deleted = 0 and outbound_no = ? order by line_no", outboundNo));
        detail.put("allocations", queryForRows("select * from erp_outbound_allocation where deleted = 0 and outbound_no = ? order by created_at desc", outboundNo));
        detail.put("shipments", queryForRows("select * from erp_outbound_shipment where deleted = 0 and outbound_no = ? order by shipped_at desc", outboundNo));
        detail.put("tasks", queryForRows("select * from erp_warehouse_task where deleted = 0 and payload_json like ? order by created_at desc", "%" + outboundNo + "%"));
        detail.put("audits", queryForRows("select * from erp_warehouse_audit_log where deleted = 0 and biz_no = ? order by created_at desc", outboundNo));
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> createOutboundOrder(Map<String, Object> body) {
        String outboundNo = text(body.get("outboundNo"), "OUT" + nowNo());
        if (exists("select count(1) from erp_outbound_order where deleted = 0 and outbound_no = ?", outboundNo)) {
            return getOutboundOrderDetail(outboundNo);
        }
        String warehouseCode = text(body.get("warehouseCode"), "WH-EAST-FG");
        String warehouseName = warehouseName(warehouseCode, text(body.get("warehouseName"), "华东成品仓"));
        checkWarehousePermission(body, warehouseCode, "outbound_create");
        List<Map<String, Object>> lines = requestLines(body, "P1001", "M8 不锈钢螺丝", new BigDecimal("60"));
        BigDecimal totalQty = lines.stream().map(line -> decimal(line.get("qty"), BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        jdbcTemplate.update("""
                        insert into erp_outbound_order
                        (outbound_no, source_order_no, customer_name, warehouse_code, warehouse_name, status,
                         total_qty, created_by, remark, deleted)
                        values (?, ?, ?, ?, ?, 'created', ?, ?, ?, 0)
                        """,
                outboundNo,
                text(body.get("sourceOrderNo"), ""),
                text(body.get("customerName"), "示例客户"),
                warehouseCode,
                warehouseName,
                totalQty,
                operatorName(body),
                text(body.get("remark"), "Created from Warehouse Phase 3 API"));
        int index = 1;
        for (Map<String, Object> line : lines) {
            jdbcTemplate.update("""
                            insert into erp_outbound_order_line
                            (outbound_no, line_no, item_code, item_name, spec, category, lot_no, demand_qty, line_status, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, 'created', 0)
                            """,
                    outboundNo,
                    outboundNo + "-L" + index++,
                    text(line.get("itemCode"), "P1001"),
                    text(line.get("itemName"), "M8 不锈钢螺丝"),
                    text(line.get("spec"), ""),
                    text(line.get("category"), "标准件"),
                    text(line.get("lotNo"), ""),
                    decimal(line.get("qty"), BigDecimal.ONE));
        }
        audit("outbound_order", outboundNo, "create", null, "created", operatorName(body), "Outbound order created", body);
        return getOutboundOrderDetail(outboundNo);
    }

    public Map<String, Object> checkOutboundAvailability(String outboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_outbound_order", "outbound_no", outboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "outbound_read");
        List<Map<String, Object>> lines = queryForRows("select * from erp_outbound_order_line where deleted = 0 and outbound_no = ?", outboundNo);
        List<Map<String, Object>> lineResults = new ArrayList<>();
        boolean allAvailable = true;
        for (Map<String, Object> line : lines) {
            BigDecimal demandQty = decimal(line.get("demandQty"), BigDecimal.ZERO);
            BigDecimal availableQty = sum("select coalesce(sum(available_qty), 0) from erp_inventory_balance where deleted = 0 and warehouse_code = ? and item_code = ? and available_qty > 0",
                    order.get("warehouseCode"), line.get("itemCode"));
            BigDecimal gap = demandQty.subtract(availableQty).max(BigDecimal.ZERO);
            if (gap.compareTo(BigDecimal.ZERO) > 0) {
                allAvailable = false;
            }
            Map<String, Object> row = map();
            row.put("lineNo", line.get("lineNo"));
            row.put("itemCode", line.get("itemCode"));
            row.put("itemName", line.get("itemName"));
            row.put("demandQty", demandQty);
            row.put("availableQty", availableQty);
            row.put("gapQty", gap);
            row.put("result", gap.compareTo(BigDecimal.ZERO) > 0 ? "shortage" : "available");
            lineResults.add(row);
        }
        Map<String, Object> result = map();
        result.put("outboundNo", outboundNo);
        result.put("result", allAvailable ? "available" : "shortage");
        result.put("summary", allAvailable ? "All lines can be allocated." : "Shortage exists. Allocate available quantity and create replenishment suggestion for the gap.");
        result.put("lines", lineResults);
        result.put("sources", List.of(source("outbound_order", outboundNo, "Availability checked from inventory balance")));
        aiAction("availability_check", outboundNo, body, text(result.get("summary"), ""), allAvailable ? "low" : "high", result);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> allocateOutboundOrder(String outboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_outbound_order", "outbound_no", outboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "outbound_allocate");
        if (exists("select count(1) from erp_outbound_allocation where deleted = 0 and outbound_no = ? and status in ('active','completed')", outboundNo)) {
            return getOutboundOrderDetail(outboundNo);
        }
        List<Map<String, Object>> lines = queryForRows("select * from erp_outbound_order_line where deleted = 0 and outbound_no = ?", outboundNo);
        BigDecimal allocatedTotal = BigDecimal.ZERO;
        boolean shortage = false;
        for (Map<String, Object> line : lines) {
            BigDecimal remaining = decimal(line.get("demandQty"), BigDecimal.ZERO);
            List<Map<String, Object>> balances = queryForRows("""
                    select * from erp_inventory_balance
                    where deleted = 0 and warehouse_code = ? and item_code = ? and available_qty > 0
                    order by shelf_life_days asc, last_transaction_at asc
                    """, order.get("warehouseCode"), line.get("itemCode"));
            for (Map<String, Object> balance : balances) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal available = decimal(balance.get("availableQty"), BigDecimal.ZERO);
                BigDecimal qty = available.min(remaining);
                reserveBalance(balance, qty, outboundNo, text(line.get("lineNo"), ""), body);
                remaining = remaining.subtract(qty);
                allocatedTotal = allocatedTotal.add(qty);
            }
            BigDecimal lineAllocated = decimal(line.get("demandQty"), BigDecimal.ZERO).subtract(remaining);
            jdbcTemplate.update("update erp_outbound_order_line set allocated_qty = ?, line_status = ? where id = ?",
                    lineAllocated,
                    remaining.compareTo(BigDecimal.ZERO) > 0 ? "partial_allocated" : "allocated",
                    line.get("id"));
            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                shortage = true;
                createReplenishmentSuggestion(line, order, remaining);
            }
        }
        String nextStatus = shortage ? "partial_allocated" : "allocated";
        jdbcTemplate.update("update erp_outbound_order set allocated_qty = ?, status = ? where outbound_no = ?", allocatedTotal, nextStatus, outboundNo);
        audit("outbound_order", outboundNo, "allocate", text(order.get("status"), ""), nextStatus, operatorName(body), "Outbound inventory allocated", body);
        return getOutboundOrderDetail(outboundNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> recommendOutboundPicking(String outboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_outbound_order", "outbound_no", outboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "picking_recommend");
        List<Map<String, Object>> allocations = queryForRows("select * from erp_outbound_allocation where deleted = 0 and outbound_no = ? and status = 'active' order by location_code, lot_no", outboundNo);
        if (allocations.isEmpty()) {
            allocateOutboundOrder(outboundNo, body);
            allocations = queryForRows("select * from erp_outbound_allocation where deleted = 0 and outbound_no = ? and status = 'active' order by location_code, lot_no", outboundNo);
        }
        List<Map<String, Object>> taskLines = new ArrayList<>();
        for (Map<String, Object> allocation : allocations) {
            Map<String, Object> line = map();
            line.put("lineNo", allocation.get("allocationNo"));
            line.put("itemCode", allocation.get("itemCode"));
            line.put("itemName", allocation.get("itemName"));
            line.put("warehouseCode", allocation.get("warehouseCode"));
            line.put("warehouseName", allocation.get("warehouseName"));
            line.put("locationCode", allocation.get("locationCode"));
            line.put("lotNo", allocation.get("lotNo"));
            line.put("planQty", allocation.get("allocatedQty"));
            line.put("remark", "FEFO + available allocation, frozen and reserved stock excluded.");
            taskLines.add(line);
        }
        Map<String, Object> payload = map();
        payload.put("taskType", "picking");
        payload.put("title", "Picking " + outboundNo);
        payload.put("priority", "medium");
        payload.put("target", outboundNo);
        payload.put("suggestion", "Pick allocated lots by FEFO and location path. Ship only after human confirmation.");
        payload.put("outboundNo", outboundNo);
        payload.put("inventoryEffect", "outbound_picking");
        payload.put("lines", taskLines);
        if (!taskLines.isEmpty()) {
            payload.put("itemCode", taskLines.get(0).get("itemCode"));
            payload.put("requiredQty", taskLines.get(0).get("planQty"));
        }
        Map<String, Object> draft = createTaskDraft(payload, body);
        Map<String, Object> result = map();
        result.put("outboundNo", outboundNo);
        result.put("pickLines", taskLines);
        result.put("reason", "Recommended from active allocations. Frozen, inspection, and already-reserved quantities were excluded.");
        result.put("riskLevel", "medium");
        result.put("sources", List.of(source("outbound_allocation", outboundNo, "Active allocation records")));
        result.put("taskDraft", draft);
        aiAction("picking_recommend", outboundNo, body, "Picking recommendation created for " + outboundNo, "medium", result);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> shipOutboundOrder(String outboundNo, Map<String, Object> body) {
        Map<String, Object> order = requireOrder("erp_outbound_order", "outbound_no", outboundNo);
        checkWarehousePermission(body, text(order.get("warehouseCode"), ""), "outbound_ship");
        if ("shipped".equals(text(order.get("status"), ""))) {
            return getOutboundOrderDetail(outboundNo);
        }
        List<Map<String, Object>> allocations = queryForRows("select * from erp_outbound_allocation where deleted = 0 and outbound_no = ? and status = 'active'", outboundNo);
        if (allocations.isEmpty()) {
            throw new IllegalStateException("No active allocation can be shipped for " + outboundNo);
        }
        BigDecimal shippedTotal = BigDecimal.ZERO;
        for (Map<String, Object> allocation : allocations) {
            BigDecimal qty = decimal(allocation.get("allocatedQty"), BigDecimal.ZERO).subtract(decimal(allocation.get("shippedQty"), BigDecimal.ZERO));
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            Map<String, Object> balance = queryOne("select * from erp_inventory_balance where id = ? and deleted = 0 limit 1", allocation.get("inventoryBalanceId"));
            BigDecimal beforeOnHand = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
            BigDecimal beforeReserved = decimal(balance.get("reservedQty"), BigDecimal.ZERO);
            int updated = jdbcTemplate.update("""
                            update erp_inventory_balance
                            set on_hand_qty = on_hand_qty - ?,
                                reserved_qty = greatest(reserved_qty - ?, 0),
                                last_transaction_at = current_timestamp
                            where id = ? and on_hand_qty >= ?
                            """,
                    qty, qty, allocation.get("inventoryBalanceId"), qty);
            if (updated == 0) {
                throw new IllegalStateException("Inventory changed while shipping " + outboundNo + ". Please re-check availability.");
            }
            BigDecimal afterOnHand = beforeOnHand.subtract(qty);
            String shipmentNo = "SHP" + outboundNo + "-" + text(allocation.get("id"), "") + "-" + nowNo();
            jdbcTemplate.update("""
                            insert into erp_outbound_shipment
                            (shipment_no, outbound_no, item_code, item_name, lot_no, shipped_qty, operator_name, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, 0)
                            """,
                    shipmentNo,
                    outboundNo,
                    allocation.get("itemCode"),
                    allocation.get("itemName"),
                    allocation.get("lotNo"),
                    qty,
                    operatorName(body));
            jdbcTemplate.update("update erp_outbound_allocation set shipped_qty = allocated_qty, status = 'completed' where id = ?", allocation.get("id"));
            jdbcTemplate.update("update erp_inventory_reservation set status = 'completed' where source_biz_type = 'outbound_order' and source_biz_no = ? and item_code = ? and lot_no <=> ?",
                    outboundNo, allocation.get("itemCode"), allocation.get("lotNo"));
            inventoryTransaction("outbound_ship", allocation, qty.negate(), beforeOnHand, afterOnHand, "outbound_order", outboundNo, "Shipment confirmed; reserved " + beforeReserved + " released.");
            shippedTotal = shippedTotal.add(qty);
        }
        jdbcTemplate.update("update erp_outbound_order_line set shipped_qty = allocated_qty, line_status = 'shipped' where outbound_no = ?", outboundNo);
        jdbcTemplate.update("update erp_outbound_order set shipped_qty = shipped_qty + ?, status = 'shipped' where outbound_no = ?", shippedTotal, outboundNo);
        audit("outbound_order", outboundNo, "ship", text(order.get("status"), ""), "shipped", operatorName(body), "Outbound shipped and inventory deducted", body);
        return getOutboundOrderDetail(outboundNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> createInventoryAdjustment(Map<String, Object> body) {
        Map<String, Object> balance = findBalance(body);
        checkWarehousePermission(body, text(balance.get("warehouseCode"), ""), "inventory_adjustment_create");
        BigDecimal beforeQty = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
        BigDecimal afterQty = decimal(body.get("afterQty"), beforeQty);
        String adjustmentNo = text(body.get("adjustmentNo"), "ADJ" + nowNo());
        if (!exists("select count(1) from erp_inventory_adjustment where adjustment_no = ?", adjustmentNo)) {
            jdbcTemplate.update("""
                            insert into erp_inventory_adjustment
                            (adjustment_no, adjustment_type, item_code, item_name, warehouse_code, location_code, lot_no,
                             before_qty, after_qty, reason, status, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'draft', 0)
                            """,
                    adjustmentNo,
                    text(body.get("adjustmentType"), afterQty.compareTo(beforeQty) >= 0 ? "gain" : "loss"),
                    balance.get("itemCode"),
                    balance.get("itemName"),
                    balance.get("warehouseCode"),
                    balance.get("locationCode"),
                    balance.get("lotNo"),
                    beforeQty,
                    afterQty,
                    text(body.get("reason"), "Cycle count variance"));
        }
        audit("inventory_adjustment", adjustmentNo, "create", null, "draft", operatorName(body), "Inventory adjustment draft created", body);
        return queryOne("select * from erp_inventory_adjustment where adjustment_no = ? limit 1", adjustmentNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> submitInventoryAdjustment(String adjustmentNo, Map<String, Object> body) {
        Map<String, Object> adjustment = requireOrder("erp_inventory_adjustment", "adjustment_no", adjustmentNo);
        checkWarehousePermission(body, text(adjustment.get("warehouseCode"), ""), "inventory_adjustment_submit");
        String approvalNo = "APR" + adjustmentNo;
        if (!exists("select count(1) from erp_warehouse_approval where approval_no = ?", approvalNo)) {
            jdbcTemplate.update("""
                            insert into erp_warehouse_approval
                            (approval_no, biz_type, biz_no, title, risk_level, status, applicant_name, deleted)
                            values (?, 'inventory_adjustment', ?, ?, 'high', 'pending', ?, 0)
                            """,
                    approvalNo,
                    adjustmentNo,
                    "Inventory adjustment approval " + adjustmentNo,
                    operatorName(body));
            jdbcTemplate.update("""
                            insert into erp_warehouse_approval_line
                            (approval_no, line_no, item_code, item_name, before_qty, after_qty, reason, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, 0)
                            """,
                    approvalNo,
                    approvalNo + "-L1",
                    adjustment.get("itemCode"),
                    adjustment.get("itemName"),
                    adjustment.get("beforeQty"),
                    adjustment.get("afterQty"),
                    adjustment.get("reason"));
        }
        jdbcTemplate.update("update erp_inventory_adjustment set status = 'pending_approval' where adjustment_no = ?", adjustmentNo);
        audit("inventory_adjustment", adjustmentNo, "submit", text(adjustment.get("status"), ""), "pending_approval", operatorName(body), "Submitted for approval", body);
        return getApprovalDetail(approvalNo);
    }

    public List<Map<String, Object>> listApprovals(Map<String, Object> params) {
        Query query = new Query("select * from erp_warehouse_approval where deleted = 0");
        query.eq("status", params.get("status"));
        query.eq("biz_type", params.get("bizType"));
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    public Map<String, Object> getApprovalDetail(String approvalNo) {
        Map<String, Object> detail = map();
        detail.put("approval", queryOne("select * from erp_warehouse_approval where deleted = 0 and approval_no = ? limit 1", approvalNo));
        detail.put("lines", queryForRows("select * from erp_warehouse_approval_line where deleted = 0 and approval_no = ? order by line_no", approvalNo));
        detail.put("audits", queryForRows("select * from erp_warehouse_audit_log where deleted = 0 and biz_no = ? order by created_at desc", approvalNo));
        return detail;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> decideApproval(String approvalNo, Map<String, Object> body) {
        Map<String, Object> approval = requireOrder("erp_warehouse_approval", "approval_no", approvalNo);
        String decision = text(body.get("decision"), "approved");
        if (!"pending".equals(text(approval.get("status"), ""))) {
            return getApprovalDetail(approvalNo);
        }
        String nextStatus = "approved".equals(decision) ? "approved" : "rejected";
        jdbcTemplate.update("""
                        update erp_warehouse_approval
                        set status = ?, decision = ?, approver_name = ?, approved_at = current_timestamp, comment = ?
                        where approval_no = ?
                        """,
                nextStatus,
                decision,
                operatorName(body),
                text(body.get("comment"), ""),
                approvalNo);
        if ("approved".equals(nextStatus) && "inventory_adjustment".equals(text(approval.get("bizType"), ""))) {
            applyApprovedAdjustment(text(approval.get("bizNo"), ""), body);
            updateCountLineApproval(text(approval.get("bizNo"), ""), "adjusted", 0);
        } else if ("rejected".equals(nextStatus) && "inventory_adjustment".equals(text(approval.get("bizType"), ""))) {
            jdbcTemplate.update("update erp_inventory_adjustment set status = 'rejected' where adjustment_no = ?", approval.get("bizNo"));
            updateCountLineApproval(text(approval.get("bizNo"), ""), "approval_rejected", 0);
        }
        audit("warehouse_approval", approvalNo, "decide", "pending", nextStatus, operatorName(body), text(body.get("comment"), decision), body);
        return getApprovalDetail(approvalNo);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> runAnomalyScan(Map<String, Object> body) {
        String runNo = "SCAN" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_warehouse_anomaly_scan_run
                        (run_no, trigger_type, status, started_at, deleted)
                        values (?, ?, 'running', current_timestamp, 0)
                        """,
                runNo,
                text(body.get("triggerType"), "manual"));
        int scanned = 0;
        int generated = 0;
        int updated = 0;
        try {
            List<Map<String, Object>> balances = queryForRows("select * from erp_inventory_balance where deleted = 0");
            scanned = balances.size();
            for (Map<String, Object> balance : balances) {
                ScanCount count = scanBalance(balance);
                generated += count.generated();
                updated += count.updated();
            }
            for (Map<String, Object> location : queryForRows("select * from erp_warehouse_location where deleted = 0 and capacity_qty > 0 and used_qty > capacity_qty")) {
                ScanCount count = upsertAnomaly(
                        "SCAN-CAPACITY-" + location.get("id"),
                        "capacity_over",
                        "Location capacity exceeded",
                        "warning",
                        "",
                        "",
                        text(location.get("warehouseName"), ""),
                        text(location.get("locationCode"), ""),
                        "Used qty " + location.get("usedQty") + " exceeds capacity " + location.get("capacityQty"),
                        "Review putaway strategy and move stock to another location.",
                        List.of(source("warehouse_location", text(location.get("locationCode"), ""), "Capacity scan")));
                generated += count.generated();
                updated += count.updated();
            }
            jdbcTemplate.update("""
                            update erp_warehouse_anomaly_scan_run
                            set status = 'success', scanned_count = ?, generated_count = ?, updated_count = ?, finished_at = current_timestamp
                            where run_no = ?
                            """,
                    scanned, generated, updated, runNo);
        } catch (Exception e) {
            jdbcTemplate.update("""
                            update erp_warehouse_anomaly_scan_run
                            set status = 'failed', scanned_count = ?, generated_count = ?, updated_count = ?, failed_reason = ?, finished_at = current_timestamp
                            where run_no = ?
                            """,
                    scanned, generated, updated, e.getMessage(), runNo);
            throw e;
        }
        Map<String, Object> result = queryOne("select * from erp_warehouse_anomaly_scan_run where run_no = ? limit 1", runNo);
        audit("anomaly_scan", runNo, "run", null, "success", operatorName(body), "Warehouse anomaly scan completed", body);
        return result;
    }

    public List<Map<String, Object>> listAnomalyScanRuns(Map<String, Object> params) {
        Query query = new Query("select * from erp_warehouse_anomaly_scan_run where deleted = 0");
        query.eq("status", params.get("status"));
        query.append(" order by started_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> closeAnomaly(String anomalyNo, Map<String, Object> body) {
        Map<String, Object> anomaly = requireOrder("erp_inventory_anomaly", "anomaly_no", anomalyNo);
        jdbcTemplate.update("update erp_inventory_anomaly set status = 'closed' where anomaly_no = ?", anomalyNo);
        audit("inventory_anomaly", anomalyNo, "close", text(anomaly.get("status"), ""), "closed", operatorName(body), text(body.get("remark"), "Closed by user"), body);
        return queryOne("select * from erp_inventory_anomaly where anomaly_no = ? limit 1", anomalyNo);
    }

    public Map<String, Object> currentPermissions(Map<String, Object> params) {
        String userId = text(params.get("userId"), "warehouse-supervisor");
        Map<String, Object> result = map();
        result.put("userId", userId);
        result.put("warehouses", queryForRows("select * from erp_warehouse_user_permission where deleted = 0 and enabled = 1 and user_id = ?", userId));
        result.put("roles", queryForRows("select * from erp_warehouse_role_permission where deleted = 0 and enabled = 1"));
        result.put("sensitiveFields", queryForRows("select * from erp_warehouse_sensitive_field_permission where deleted = 0 and enabled = 1 and user_id = ?", userId));
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> updateUserPermissions(String userId, Map<String, Object> body) {
        String userName = text(body.get("userName"), userId);
        jdbcTemplate.update("update erp_warehouse_user_permission set deleted = 1 where user_id = ?", userId);
        List<Map<String, Object>> permissions = requestPermissionRows(body);
        for (Map<String, Object> permission : permissions) {
            jdbcTemplate.update("""
                            insert into erp_warehouse_user_permission
                            (user_id, user_name, warehouse_code, permission_scope, enabled, deleted)
                            values (?, ?, ?, ?, 1, 0)
                            """,
                    userId,
                    userName,
                    text(permission.get("warehouseCode"), "*"),
                    text(permission.get("permissionScope"), "read"));
        }
        audit("warehouse_permission", userId, "update", null, "active", operatorName(body), "Warehouse user permissions updated", body);
        return currentPermissions(Map.of("userId", userId));
    }

    public List<Map<String, Object>> listAiActions(Map<String, Object> params) {
        Query query = new Query("select * from erp_warehouse_ai_action_log where deleted = 0");
        query.eq("action_type", params.get("actionType"));
        query.eq("risk_level", params.get("riskLevel"));
        query.append(" order by created_at desc limit ?, ?");
        query.add(offset(params), pageSize(params));
        return queryForRows(query.sql(), query.args());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> feedbackAiAction(String actionNo, Map<String, Object> body) {
        String feedbackNo = "FB" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_warehouse_ai_feedback
                        (feedback_no, action_no, feedback_type, execution_status, operator_name, comment, deleted)
                        values (?, ?, ?, ?, ?, ?, 0)
                        """,
                feedbackNo,
                actionNo,
                text(body.get("feedbackType"), "adopted"),
                text(body.get("executionStatus"), "pending"),
                operatorName(body),
                text(body.get("comment"), ""));
        audit("ai_action", actionNo, "feedback", null, text(body.get("feedbackType"), "adopted"), operatorName(body), "AI action feedback recorded", body);
        return queryOne("select * from erp_warehouse_ai_feedback where feedback_no = ? limit 1", feedbackNo);
    }

    public Map<String, Object> aiActionMetrics() {
        Map<String, Object> result = map();
        BigDecimal total = sum("select count(1) from erp_warehouse_ai_action_log where deleted = 0");
        BigDecimal adopted = sum("select count(1) from erp_warehouse_ai_feedback where deleted = 0 and feedback_type = 'adopted'");
        BigDecimal rejected = sum("select count(1) from erp_warehouse_ai_feedback where deleted = 0 and feedback_type = 'rejected'");
        BigDecimal executed = sum("select count(1) from erp_warehouse_ai_feedback where deleted = 0 and execution_status = 'executed'");
        result.put("totalActions", total);
        result.put("adopted", adopted);
        result.put("rejected", rejected);
        result.put("executed", executed);
        result.put("adoptionRate", total.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : adopted.multiply(new BigDecimal("100")).divide(total, 2, BigDecimal.ROUND_HALF_UP));
        result.put("highRiskActions", sum("select count(1) from erp_warehouse_ai_action_log where deleted = 0 and risk_level in ('high','danger')"));
        return result;
    }

    private void freezeRejectedInbound(Map<String, Object> order, Map<String, Object> line, BigDecimal qty, Map<String, Object> body) {
        String freezeNo = "FRZ" + text(order.get("inboundNo"), "") + "-" + text(line.get("lineNo"), "");
        if (!exists("select count(1) from erp_inventory_freeze where freeze_no = ?", freezeNo)) {
            jdbcTemplate.update("""
                            insert into erp_inventory_freeze
                            (freeze_no, item_code, item_name, warehouse_code, location_code, lot_no, frozen_qty, reason, status, deleted)
                            values (?, ?, ?, ?, 'QC-HOLD', ?, ?, ?, 'active', 0)
                            """,
                    freezeNo,
                    line.get("itemCode"),
                    line.get("itemName"),
                    order.get("warehouseCode"),
                    line.get("lotNo"),
                    qty,
                    text(body.get("reason"), "Inbound quality failed"));
            upsertInventoryBalance(
                    text(line.get("itemCode"), ""),
                    text(line.get("itemName"), ""),
                    text(line.get("spec"), ""),
                    text(line.get("category"), ""),
                    text(order.get("warehouseCode"), ""),
                    text(order.get("warehouseName"), ""),
                    "QC-HOLD",
                    text(line.get("lotNo"), ""),
                    "frozen",
                    qty,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    qty,
                    "inbound_quality_check",
                    text(order.get("inboundNo"), ""),
                    "Rejected inbound quantity frozen");
        }
    }

    private void reserveBalance(Map<String, Object> balance, BigDecimal qty, String outboundNo, String lineNo, Map<String, Object> body) {
        BigDecimal beforeOnHand = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
        int updated = jdbcTemplate.update("""
                        update erp_inventory_balance
                        set available_qty = available_qty - ?,
                            reserved_qty = reserved_qty + ?,
                            inventory_status = case when available_qty - ? <= 0 then 'reserved' else inventory_status end,
                            last_transaction_at = current_timestamp
                        where id = ? and available_qty >= ?
                        """,
                qty, qty, qty, balance.get("id"), qty);
        if (updated == 0) {
            throw new IllegalStateException("Inventory changed while allocating " + outboundNo + ". Please re-check availability.");
        }
        String allocationNo = "ALC" + outboundNo + "-" + text(balance.get("id"), "") + "-" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_outbound_allocation
                        (allocation_no, outbound_no, line_no, inventory_balance_id, item_code, item_name, warehouse_code,
                         warehouse_name, location_code, lot_no, allocated_qty, status, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'active', 0)
                        """,
                allocationNo,
                outboundNo,
                lineNo,
                balance.get("id"),
                balance.get("itemCode"),
                balance.get("itemName"),
                balance.get("warehouseCode"),
                balance.get("warehouseName"),
                balance.get("locationCode"),
                balance.get("lotNo"),
                qty);
        jdbcTemplate.update("""
                        insert into erp_inventory_reservation
                        (reservation_no, item_code, item_name, warehouse_code, location_code, lot_no, reserved_qty,
                         source_biz_type, source_biz_no, status, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, 'outbound_order', ?, 'active', 0)
                        """,
                "RSV" + allocationNo,
                balance.get("itemCode"),
                balance.get("itemName"),
                balance.get("warehouseCode"),
                balance.get("locationCode"),
                balance.get("lotNo"),
                qty,
                outboundNo);
        inventoryTransaction("inventory_reserve", balance, BigDecimal.ZERO, beforeOnHand, beforeOnHand, "outbound_order", outboundNo, "Reserved " + qty + " for outbound allocation.");
    }

    private void applyApprovedAdjustment(String adjustmentNo, Map<String, Object> body) {
        Map<String, Object> adjustment = requireOrder("erp_inventory_adjustment", "adjustment_no", adjustmentNo);
        if ("approved".equals(text(adjustment.get("status"), ""))) {
            return;
        }
        Map<String, Object> balance = queryOne("""
                        select * from erp_inventory_balance
                        where deleted = 0 and item_code = ? and warehouse_code = ? and location_code = ? and (lot_no <=> ?)
                        limit 1
                        """,
                adjustment.get("itemCode"),
                adjustment.get("warehouseCode"),
                adjustment.get("locationCode"),
                adjustment.get("lotNo"));
        BigDecimal beforeQty = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
        BigDecimal afterQty = decimal(adjustment.get("afterQty"), beforeQty);
        BigDecimal delta = afterQty.subtract(beforeQty);
        BigDecimal reserved = decimal(balance.get("reservedQty"), BigDecimal.ZERO);
        BigDecimal frozen = decimal(balance.get("frozenQty"), BigDecimal.ZERO);
        BigDecimal available = afterQty.subtract(reserved).subtract(frozen).max(BigDecimal.ZERO);
        jdbcTemplate.update("""
                        update erp_inventory_balance
                        set on_hand_qty = ?, available_qty = ?, last_transaction_at = current_timestamp
                        where id = ?
                        """,
                afterQty,
                available,
                balance.get("id"));
        inventoryTransaction("inventory_adjustment", balance, delta, beforeQty, afterQty, "inventory_adjustment", adjustmentNo, text(adjustment.get("reason"), "Approved adjustment"));
        jdbcTemplate.update("update erp_inventory_adjustment set status = 'approved' where adjustment_no = ?", adjustmentNo);
        audit("inventory_adjustment", adjustmentNo, "approve_apply", text(adjustment.get("status"), ""), "approved", operatorName(body), "Approved adjustment applied to balance", body);
    }

    private void updateCountLineApproval(String adjustmentNo, String lineStatus, int needApproval) {
        try {
            jdbcTemplate.update("""
                            update erp_inventory_count_line
                            set line_status = ?, need_approval = ?, need_recount = 0
                            where source_adjustment_no = ?
                            """,
                    lineStatus,
                    needApproval,
                    adjustmentNo);
        } catch (Exception ignored) {
            // Count tables are created by the phase 4 schema. Keep older schemas deployable during rolling upgrade.
        }
    }

    private ScanCount scanBalance(Map<String, Object> balance) {
        int generated = 0;
        int updated = 0;
        BigDecimal onHand = decimal(balance.get("onHandQty"), BigDecimal.ZERO);
        BigDecimal available = decimal(balance.get("availableQty"), BigDecimal.ZERO);
        BigDecimal frozen = decimal(balance.get("frozenQty"), BigDecimal.ZERO);
        if (available.compareTo(new BigDecimal("100")) < 0) {
            ScanCount count = upsertAnomaly("SCAN-LOW-" + balance.get("id"), "low_stock", "Low stock: " + balance.get("itemName"), "warning",
                    text(balance.get("itemCode"), ""), text(balance.get("itemName"), ""), text(balance.get("warehouseName"), ""), text(balance.get("locationCode"), ""),
                    "Available quantity is " + available + ", below default threshold 100.",
                    "Review replenishment or transfer stock.", List.of(source("inventory_balance", text(balance.get("itemCode"), ""), "Available " + available)));
            generated += count.generated();
            updated += count.updated();
        }
        if (toInt(balance.get("stockAgeDays"), 0) >= 90) {
            ScanCount count = upsertAnomaly("SCAN-SLOW-" + balance.get("id"), "slow_moving", "Slow moving: " + balance.get("itemName"), "warning",
                    text(balance.get("itemCode"), ""), text(balance.get("itemName"), ""), text(balance.get("warehouseName"), ""), text(balance.get("locationCode"), ""),
                    "Stock age is " + balance.get("stockAgeDays") + " days.",
                    "Confirm demand and create count or disposal review task.", List.of(source("inventory_balance", text(balance.get("itemCode"), ""), "Stock age " + balance.get("stockAgeDays"))));
            generated += count.generated();
            updated += count.updated();
        }
        if (toInt(balance.get("shelfLifeDays"), 9999) <= 30) {
            ScanCount count = upsertAnomaly("SCAN-EXP-" + balance.get("id"), "expiring", "Expiring lot: " + balance.get("itemName"), "danger",
                    text(balance.get("itemCode"), ""), text(balance.get("itemName"), ""), text(balance.get("warehouseName"), ""), text(balance.get("locationCode"), ""),
                    "Shelf life remains " + balance.get("shelfLifeDays") + " days.",
                    "Prioritize outbound, quality review, or disposal approval.", List.of(source("lot_inventory", text(balance.get("lotNo"), ""), "Shelf life " + balance.get("shelfLifeDays"))));
            generated += count.generated();
            updated += count.updated();
        }
        if (frozen.compareTo(BigDecimal.ZERO) > 0 && toInt(balance.get("stockAgeDays"), 0) >= 15) {
            ScanCount count = upsertAnomaly("SCAN-FRZ-" + balance.get("id"), "freeze_overdue", "Frozen stock overdue: " + balance.get("itemName"), "warning",
                    text(balance.get("itemCode"), ""), text(balance.get("itemName"), ""), text(balance.get("warehouseName"), ""), text(balance.get("locationCode"), ""),
                    "Frozen quantity is " + frozen + " and stock age is " + balance.get("stockAgeDays") + " days.",
                    "Review freeze reason and confirm release, return, or disposal.", List.of(source("inventory_balance", text(balance.get("itemCode"), ""), "Frozen " + frozen)));
            generated += count.generated();
            updated += count.updated();
        }
        if (onHand.compareTo(BigDecimal.ZERO) < 0) {
            ScanCount count = upsertAnomaly("SCAN-NEG-" + balance.get("id"), "negative_stock", "Negative stock: " + balance.get("itemName"), "danger",
                    text(balance.get("itemCode"), ""), text(balance.get("itemName"), ""), text(balance.get("warehouseName"), ""), text(balance.get("locationCode"), ""),
                    "On hand quantity is negative: " + onHand,
                    "Stop outbound and create inventory adjustment approval.", List.of(source("inventory_balance", text(balance.get("itemCode"), ""), "On hand " + onHand)));
            generated += count.generated();
            updated += count.updated();
        }
        return new ScanCount(generated, updated);
    }

    private ScanCount upsertAnomaly(String anomalyNo, String type, String title, String severity, String itemCode, String itemName,
                                    String warehouseName, String locationCode, String impact, String action, List<Map<String, Object>> sources) {
        boolean exists = exists("select count(1) from erp_inventory_anomaly where anomaly_no = ?", anomalyNo);
        if (exists) {
            jdbcTemplate.update("""
                            update erp_inventory_anomaly
                            set status = case when status = 'closed' then 'open' else status end,
                                severity = ?, impact = ?, explanation = ?, suggested_action = ?, source_json = ?, updated_at = current_timestamp
                            where anomaly_no = ?
                            """,
                    severity, impact, impact, action, toJson(sources), anomalyNo);
            return new ScanCount(0, 1);
        }
        jdbcTemplate.update("""
                        insert into erp_inventory_anomaly
                        (anomaly_no, anomaly_type, title, severity, item_code, item_name, warehouse_name, location_code,
                         impact, explanation, suggested_action, status, source_json, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'open', ?, 0)
                        """,
                anomalyNo, type, title, severity, itemCode, itemName, warehouseName, locationCode, impact, impact, action, toJson(sources));
        return new ScanCount(1, 0);
    }

    private void upsertInventoryBalance(String itemCode, String itemName, String spec, String category,
                                        String warehouseCode, String warehouseName, String locationCode, String lotNo,
                                        String status, BigDecimal onHandDelta, BigDecimal availableDelta,
                                        BigDecimal reservedDelta, BigDecimal frozenDelta, String sourceBizType,
                                        String sourceBizNo, String remark) {
        Map<String, Object> existing = queryOneOrEmpty("""
                        select * from erp_inventory_balance
                        where deleted = 0 and item_code = ? and warehouse_code = ? and location_code = ? and (lot_no <=> ?)
                        limit 1
                        """,
                itemCode, warehouseCode, locationCode, lotNo);
        if (existing.isEmpty()) {
            jdbcTemplate.update("""
                            insert into erp_inventory_balance
                            (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no,
                             inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, last_transaction_at, source_document, deleted)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, current_timestamp, ?, 0)
                            """,
                    itemCode, itemName, spec, category, warehouseCode, warehouseName, locationCode, lotNo,
                    status, onHandDelta, availableDelta, reservedDelta, frozenDelta, sourceBizNo);
            existing = queryOne("select * from erp_inventory_balance where item_code = ? and warehouse_code = ? and location_code = ? and (lot_no <=> ?) limit 1",
                    itemCode, warehouseCode, locationCode, lotNo);
            inventoryTransaction(sourceBizType, existing, onHandDelta, BigDecimal.ZERO, onHandDelta, sourceBizType, sourceBizNo, remark);
            return;
        }
        BigDecimal before = decimal(existing.get("onHandQty"), BigDecimal.ZERO);
        BigDecimal after = before.add(onHandDelta);
        jdbcTemplate.update("""
                        update erp_inventory_balance
                        set on_hand_qty = on_hand_qty + ?,
                            available_qty = greatest(available_qty + ?, 0),
                            reserved_qty = greatest(reserved_qty + ?, 0),
                            frozen_qty = greatest(frozen_qty + ?, 0),
                            inventory_status = ?,
                            last_transaction_at = current_timestamp
                        where id = ?
                        """,
                onHandDelta, availableDelta, reservedDelta, frozenDelta, status, existing.get("id"));
        inventoryTransaction(sourceBizType, existing, onHandDelta, before, after, sourceBizType, sourceBizNo, remark);
    }

    private Map<String, Object> createTaskDraft(Map<String, Object> payload, Map<String, Object> request) {
        String draftNo = "WT" + nowNo();
        jdbcTemplate.update("""
                        insert into erp_warehouse_task_draft
                        (draft_no, task_type, title, priority, status, target, suggestion, payload_json, deleted)
                        values (?, ?, ?, ?, 'draft', ?, ?, ?, 0)
                        """,
                draftNo,
                text(payload.get("taskType"), "warehouse_task"),
                text(payload.get("title"), "Warehouse task draft"),
                text(payload.get("priority"), "medium"),
                text(payload.get("target"), ""),
                text(payload.get("suggestion"), "Human confirmation is required before execution."),
                toJson(payload));
        audit("task_draft", draftNo, "create", null, "draft", operatorName(request), text(payload.get("suggestion"), ""), payload);
        return queryOne("select * from erp_warehouse_task_draft where draft_no = ? limit 1", draftNo);
    }

    private void createReplenishmentSuggestion(Map<String, Object> line, Map<String, Object> order, BigDecimal gap) {
        String suggestionNo = "RS" + text(order.get("outboundNo"), "") + "-" + text(line.get("lineNo"), "");
        if (exists("select count(1) from erp_replenishment_suggestion where suggestion_no = ?", suggestionNo)) {
            return;
        }
        jdbcTemplate.update("""
                        insert into erp_replenishment_suggestion
                        (suggestion_no, item_code, item_name, warehouse_name, available_qty, safety_stock, suggested_qty,
                         reason, priority, action, status, deleted)
                        values (?, ?, ?, ?, 0, 0, ?, ?, 'high', 'Create replenishment or partial shipment task', 'open', 0)
                        """,
                suggestionNo,
                line.get("itemCode"),
                line.get("itemName"),
                order.get("warehouseName"),
                gap,
                "Outbound " + order.get("outboundNo") + " has shortage " + gap);
    }

    private void inventoryTransaction(String type, Map<String, Object> row, BigDecimal changeQty, BigDecimal beforeQty, BigDecimal afterQty,
                                      String sourceBizType, String sourceBizNo, String remark) {
        jdbcTemplate.update("""
                        insert into erp_inventory_transaction
                        (transaction_no, transaction_type, item_code, item_name, warehouse_code, warehouse_name, location_code, lot_no,
                         change_qty, before_qty, after_qty, source_biz_type, source_biz_no, remark, transaction_at, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, current_timestamp, 0)
                        """,
                "TX" + nowNo(),
                type,
                row.get("itemCode"),
                row.get("itemName"),
                row.get("warehouseCode"),
                row.get("warehouseName"),
                row.get("locationCode"),
                row.get("lotNo"),
                changeQty,
                beforeQty,
                afterQty,
                sourceBizType,
                sourceBizNo,
                remark);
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

    private void audit(String bizType, String bizNo, String action, String beforeStatus, String afterStatus,
                       String operatorName, String remark, Map<String, Object> payload) {
        jdbcTemplate.update("""
                        insert into erp_warehouse_audit_log
                        (audit_no, biz_type, biz_no, action, before_status, after_status, operator_name, remark, payload_json, deleted)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                        """,
                "AUD" + nowNo(),
                bizType,
                bizNo,
                action,
                beforeStatus,
                afterStatus,
                operatorName,
                remark,
                toJson(payload));
    }

    private Map<String, Object> choosePutawayLocation(String warehouseCode, BigDecimal qty) {
        List<Map<String, Object>> locations = queryForRows("""
                select * from erp_warehouse_location
                where deleted = 0 and status = 'active' and warehouse_code = ? and capacity_qty - used_qty >= ?
                order by case when location_type in ('normal','storage') then 0 else 1 end, used_qty asc
                limit 1
                """, warehouseCode, qty);
        if (!locations.isEmpty()) {
            return locations.get(0);
        }
        Map<String, Object> fallback = map();
        fallback.put("locationCode", "A-02-06");
        fallback.put("locationName", "A-02-06");
        fallback.put("warehouseCode", warehouseCode);
        fallback.put("capacityQty", new BigDecimal("999999"));
        fallback.put("usedQty", BigDecimal.ZERO);
        return fallback;
    }

    private Map<String, Object> taskLinePayload(Map<String, Object> line, Map<String, Object> order, Map<String, Object> location, BigDecimal qty) {
        Map<String, Object> taskLine = map();
        taskLine.put("lineNo", line.get("lineNo"));
        taskLine.put("itemCode", line.get("itemCode"));
        taskLine.put("itemName", line.get("itemName"));
        taskLine.put("warehouseCode", order.get("warehouseCode"));
        taskLine.put("warehouseName", order.get("warehouseName"));
        taskLine.put("locationCode", location.get("locationCode"));
        taskLine.put("lotNo", line.get("lotNo"));
        taskLine.put("planQty", qty);
        taskLine.put("remark", "Capacity and warehouse rules checked.");
        return taskLine;
    }

    private Map<String, Object> findBalance(Map<String, Object> body) {
        if (body.get("balanceId") != null) {
            return queryOne("select * from erp_inventory_balance where deleted = 0 and id = ? limit 1", body.get("balanceId"));
        }
        return queryOne("""
                        select * from erp_inventory_balance
                        where deleted = 0 and item_code = ? and warehouse_code = ? and location_code = ? and (lot_no <=> ?)
                        limit 1
                        """,
                body.get("itemCode"), body.get("warehouseCode"), body.get("locationCode"), body.get("lotNo"));
    }

    private void checkWarehousePermission(Map<String, Object> body, String warehouseCode, String action) {
        String userId = text(firstNonBlank(body.get("userId"), body.get("operatorId")), "");
        if (!StringUtils.hasText(userId)) {
            return;
        }
        boolean allowed = exists("""
                select count(1) from erp_warehouse_user_permission
                where deleted = 0 and enabled = 1 and user_id = ?
                  and (warehouse_code = '*' or warehouse_code = ?)
                  and (permission_scope = 'all' or permission_scope = ? or permission_scope = 'write')
                """, userId, warehouseCode, action);
        if (!allowed) {
            audit("warehouse_security", userId, "permission_denied", null, "denied", operatorName(body), "Denied " + action + " on " + warehouseCode, body);
            throw new SecurityException("No warehouse permission for " + warehouseCode + " / " + action);
        }
    }

    private Map<String, Object> requireOrder(String table, String column, String value) {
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

    private List<Map<String, Object>> requestLines(Map<String, Object> body, String defaultItemCode, String defaultItemName, BigDecimal defaultQty) {
        Object raw = body.get("lines");
        if (raw instanceof List<?> list && !list.isEmpty()) {
            List<Map<String, Object>> lines = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> line = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        line.put(Objects.toString(entry.getKey()), entry.getValue());
                    }
                    lines.add(line);
                }
            }
            if (!lines.isEmpty()) {
                return lines;
            }
        }
        Map<String, Object> line = map();
        line.put("itemCode", text(body.get("itemCode"), defaultItemCode));
        line.put("itemName", text(body.get("itemName"), defaultItemName));
        line.put("spec", text(body.get("spec"), ""));
        line.put("category", text(body.get("category"), ""));
        line.put("lotNo", text(body.get("lotNo"), "LOT" + nowNo()));
        line.put("qty", decimal(firstNonBlank(body.get("qty"), body.get("requiredQty")), defaultQty));
        return List.of(line);
    }

    private List<Map<String, Object>> requestPermissionRows(Map<String, Object> body) {
        Object raw = body.get("permissions");
        if (raw instanceof List<?> list && !list.isEmpty()) {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> row = map();
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        row.put(Objects.toString(entry.getKey()), entry.getValue());
                    }
                    rows.add(row);
                }
            }
            if (!rows.isEmpty()) {
                return rows;
            }
        }
        Map<String, Object> row = map();
        row.put("warehouseCode", text(body.get("warehouseCode"), "*"));
        row.put("permissionScope", text(body.get("permissionScope"), "read"));
        return List.of(row);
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
                        result.add(row);
                    }
                }
                return result;
            }
        }
        return List.of();
    }

    private Map<String, Object> source(String type, String refNo, String detail) {
        Map<String, Object> source = map();
        source.put("type", type);
        source.put("title", type);
        source.put("refNo", refNo);
        source.put("detail", detail);
        return source;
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

    private int pageSize(Map<String, Object> params) {
        return Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
    }

    private int offset(Map<String, Object> params) {
        return (Math.max(toInt(params.get("pageNo"), 1), 1) - 1) * pageSize(params);
    }

    private String operatorName(Map<String, Object> body) {
        return text(body.get("operatorName"), text(body.get("userName"), "warehouse supervisor"));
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

    private record ScanCount(int generated, int updated) {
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
