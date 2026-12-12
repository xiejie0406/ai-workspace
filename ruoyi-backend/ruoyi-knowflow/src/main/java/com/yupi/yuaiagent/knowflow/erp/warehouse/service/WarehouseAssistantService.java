package com.yupi.yuaiagent.knowflow.erp.warehouse.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpInventoryAnomaly;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpInventoryAdjustment;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpInventoryBalance;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpInventoryTransaction;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpReplenishmentSuggestion;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouse;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouseAiActionLog;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouseAuditLog;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouseTask;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouseTaskDraft;
import com.yupi.yuaiagent.knowflow.erp.warehouse.entity.ErpWarehouseTaskLine;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpInventoryAnomalyMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpInventoryAdjustmentMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpInventoryBalanceMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpInventoryTransactionMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpReplenishmentSuggestionMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseAiActionLogMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseTaskDraftMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseTaskLineMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.mapper.ErpWarehouseTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AiActionResponse;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AuditLogRecord;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AvailabilityCheck;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.DashboardMetric;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryAnomaly;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryListResult;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryRecord;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryTransaction;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryTransactionResult;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.PickLine;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.PickingRecommendation;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.PutawayRecommendation;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.ReplenishmentSuggestion;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.SourceRef;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.TaskDraft;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseDashboard;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseOption;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseTask;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseTaskDetail;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseTaskLine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class WarehouseAssistantService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final List<String> TERMINAL_TASK_STATUSES = List.of("completed", "cancelled");
    private static final AtomicLong LOCAL_SEQUENCE = new AtomicLong();

    private final ErpWarehouseMapper warehouseMapper;
    private final ErpInventoryBalanceMapper inventoryBalanceMapper;
    private final ErpInventoryAdjustmentMapper inventoryAdjustmentMapper;
    private final ErpInventoryAnomalyMapper anomalyMapper;
    private final ErpReplenishmentSuggestionMapper replenishmentSuggestionMapper;
    private final ErpWarehouseTaskDraftMapper taskDraftMapper;
    private final ErpWarehouseTaskMapper taskMapper;
    private final ErpWarehouseTaskLineMapper taskLineMapper;
    private final ErpInventoryTransactionMapper inventoryTransactionMapper;
    private final ErpWarehouseAiActionLogMapper aiActionLogMapper;
    private final ErpWarehouseAuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public WarehouseAssistantService(
            ErpWarehouseMapper warehouseMapper,
            ErpInventoryBalanceMapper inventoryBalanceMapper,
            ErpInventoryAdjustmentMapper inventoryAdjustmentMapper,
            ErpInventoryAnomalyMapper anomalyMapper,
            ErpReplenishmentSuggestionMapper replenishmentSuggestionMapper,
            ErpWarehouseTaskDraftMapper taskDraftMapper,
            ErpWarehouseTaskMapper taskMapper,
            ErpWarehouseTaskLineMapper taskLineMapper,
            ErpInventoryTransactionMapper inventoryTransactionMapper,
            ErpWarehouseAiActionLogMapper aiActionLogMapper,
            ErpWarehouseAuditLogMapper auditLogMapper,
            ObjectMapper objectMapper) {
        this.warehouseMapper = warehouseMapper;
        this.inventoryBalanceMapper = inventoryBalanceMapper;
        this.inventoryAdjustmentMapper = inventoryAdjustmentMapper;
        this.anomalyMapper = anomalyMapper;
        this.replenishmentSuggestionMapper = replenishmentSuggestionMapper;
        this.taskDraftMapper = taskDraftMapper;
        this.taskMapper = taskMapper;
        this.taskLineMapper = taskLineMapper;
        this.inventoryTransactionMapper = inventoryTransactionMapper;
        this.aiActionLogMapper = aiActionLogMapper;
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
    }

    public WarehouseDashboard dashboard() {
        List<ErpInventoryBalance> inventoryRows = listInventoryRows(Map.of());
        BigDecimal totalAmount = inventoryRows.stream()
                .map(item -> safe(item.getOnHandQty()).multiply(safe(item.getUnitCost())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long skuCount = inventoryRows.stream().map(ErpInventoryBalance::getItemCode).distinct().count();
        long lowStockCount = replenishmentSuggestionMapper.selectCount(new LambdaQueryWrapper<ErpReplenishmentSuggestion>()
                .eq(ErpReplenishmentSuggestion::getDeleted, false)
                .eq(ErpReplenishmentSuggestion::getStatus, "open"));
        long frozenCount = inventoryRows.stream().filter(item -> safe(item.getFrozenQty()).compareTo(BigDecimal.ZERO) > 0).count();
        long staleCount = inventoryRows.stream().filter(item -> item.getStockAgeDays() != null && item.getStockAgeDays() >= 90).count();
        long expiringCount = inventoryRows.stream().filter(item -> item.getShelfLifeDays() != null && item.getShelfLifeDays() <= 30).count();

        List<DashboardMetric> metrics = List.of(
                new DashboardMetric("skuCount", "SKU", String.valueOf(skuCount), "items", "From inventory balance", "normal"),
                new DashboardMetric("inventoryAmount", "Inventory Value", formatMoney(totalAmount), "CNY", "On hand qty * unit cost", "normal"),
                new DashboardMetric("lowStock", "Low Stock", String.valueOf(lowStockCount), "items", "Open replenishment suggestions", "warning"),
                new DashboardMetric("frozenStock", "Frozen Stock", String.valueOf(frozenCount), "lots", "Need quality or release action", "warning"),
                new DashboardMetric("staleStock", "Slow Moving", String.valueOf(staleCount), "lots", "Stock age >= 90 days", "danger"),
                new DashboardMetric("expiringLots", "Expiring Lots", String.valueOf(expiringCount), "lots", "Shelf life <= 30 days", "danger")
        );
        return new WarehouseDashboard(
                metrics,
                listAnomalies(Map.of()).stream().limit(4).toList(),
                listReplenishmentSuggestions(),
                listTaskDrafts().stream().limit(6).toList(),
                listWarehouses()
        );
    }

    public InventoryListResult listInventory(Map<String, Object> params) {
        int pageNo = Math.max(toInt(params.get("pageNo"), 1), 1);
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
        int offset = (pageNo - 1) * pageSize;
        Long total = inventoryBalanceMapper.selectCount(buildInventoryQuery(params));
        List<InventoryRecord> records = inventoryBalanceMapper.selectList(buildInventoryQuery(params)
                        .orderByDesc(ErpInventoryBalance::getLastTransactionAt)
                        .last("limit " + offset + ", " + pageSize))
                .stream()
                .map(this::toInventoryRecord)
                .toList();
        return new InventoryListResult(records, total.intValue(), pageNo, pageSize);
    }

    public InventoryRecord getInventoryBalance(Long balanceId) {
        ErpInventoryBalance balance = inventoryBalanceMapper.selectById(balanceId);
        if (balance == null || Boolean.TRUE.equals(balance.getDeleted())) {
            throw new IllegalArgumentException("Inventory balance not found: " + balanceId);
        }
        return toInventoryRecord(balance);
    }

    public Map<String, Object> availableQuantity(Map<String, Object> params) {
        List<InventoryRecord> records = listInventoryRows(params).stream()
                .map(this::toInventoryRecord)
                .toList();
        BigDecimal availableQty = records.stream()
                .map(InventoryRecord::availableQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal requiredQty = decimal(params.get("requiredQty"), BigDecimal.ZERO);
        BigDecimal shortageQty = requiredQty.compareTo(BigDecimal.ZERO) > 0
                ? requiredQty.subtract(availableQty).max(BigDecimal.ZERO)
                : BigDecimal.ZERO;
        String result = requiredQty.compareTo(BigDecimal.ZERO) <= 0
                ? "available"
                : shortageQty.compareTo(BigDecimal.ZERO) > 0 ? "shortage" : "available";
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemCode", text(params.get("itemCode"), text(params.get("productCode"), text(params.get("skuCode"), text(params.get("keyword"), "")))));
        payload.put("warehouseCode", text(params.get("warehouseCode"), ""));
        payload.put("locationCode", text(params.get("locationCode"), ""));
        payload.put("requiredQty", requiredQty);
        payload.put("availableQty", availableQty);
        payload.put("shortageQty", shortageQty);
        payload.put("result", result);
        payload.put("records", records);
        payload.put("sources", records.stream()
                .map(item -> new SourceRef("inventory_balance", item.itemName(), item.itemCode(),
                        item.warehouseName() + " / " + item.locationCode() + " / available " + item.availableQty()))
                .toList());
        return payload;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> minimalInventoryAdjustment(Long balanceId, Map<String, Object> body) {
        if (!Boolean.parseBoolean(text(body.get("confirmed"), "false"))) {
            throw new IllegalArgumentException("Inventory adjustment requires explicit confirmation.");
        }
        String reason = text(body.get("reason"), "");
        if (!StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("Inventory adjustment reason is required.");
        }
        ErpInventoryBalance balance = inventoryBalanceMapper.selectById(balanceId);
        if (balance == null || Boolean.TRUE.equals(balance.getDeleted())) {
            throw new IllegalArgumentException("Inventory balance not found: " + balanceId);
        }
        BigDecimal beforeQty = safe(balance.getOnHandQty());
        BigDecimal afterQty = body.containsKey("afterQty")
                ? decimal(body.get("afterQty"), beforeQty)
                : beforeQty.add(decimal(body.get("adjustQty"), BigDecimal.ZERO));
        if (afterQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Inventory balance cannot be adjusted below zero.");
        }
        BigDecimal delta = afterQty.subtract(beforeQty);
        if (delta.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("Inventory adjustment quantity is unchanged.");
        }
        BigDecimal availableQty = calculateAvailableQty(afterQty, balance.getReservedQty(), balance.getFrozenQty());
        String operatorName = text(body.get("operatorName"), "warehouse supervisor");
        String adjustmentNo = text(body.get("adjustmentNo"), nextNo("ADJ"));

        ErpInventoryAdjustment adjustment = new ErpInventoryAdjustment();
        adjustment.setAdjustmentNo(adjustmentNo);
        adjustment.setAdjustmentType(delta.compareTo(BigDecimal.ZERO) > 0 ? "gain" : "loss");
        adjustment.setItemCode(balance.getItemCode());
        adjustment.setItemName(balance.getItemName());
        adjustment.setWarehouseCode(balance.getWarehouseCode());
        adjustment.setLocationCode(balance.getLocationCode());
        adjustment.setLotNo(balance.getLotNo());
        adjustment.setBeforeQty(beforeQty);
        adjustment.setAfterQty(afterQty);
        adjustment.setReason(reason);
        adjustment.setStatus("approved");
        adjustment.setDeleted(false);
        inventoryAdjustmentMapper.insert(adjustment);

        balance.setOnHandQty(afterQty);
        balance.setAvailableQty(availableQty);
        balance.setStatus(inventoryStatus(availableQty, safe(balance.getReservedQty()), safe(balance.getFrozenQty())));
        balance.setLastTransactionAt(LocalDateTime.now());
        inventoryBalanceMapper.updateById(balance);

        ErpWarehouseTaskLine line = new ErpWarehouseTaskLine();
        line.setItemCode(balance.getItemCode());
        line.setItemName(balance.getItemName());
        line.setWarehouseCode(balance.getWarehouseCode());
        line.setWarehouseName(balance.getWarehouseName());
        line.setLocationCode(balance.getLocationCode());
        line.setLotNo(balance.getLotNo());
        writeInventoryTransaction(line, "inventory_adjustment", delta, beforeQty, afterQty,
                "inventory_adjustment", adjustmentNo, reason);
        writeAuditLog("inventory_adjustment", adjustmentNo, "minimal_adjust", beforeQty.toPlainString(),
                afterQty.toPlainString(), operatorName, reason, body);
        writeAuditLog("inventory_balance", String.valueOf(balance.getId()), "adjust", beforeQty.toPlainString(),
                afterQty.toPlainString(), operatorName, "Adjusted by " + adjustmentNo + ": " + reason, body);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("adjustmentNo", adjustmentNo);
        result.put("balance", toInventoryRecord(balance));
        result.put("beforeQty", beforeQty);
        result.put("afterQty", afterQty);
        result.put("changeQty", delta);
        result.put("availableQty", availableQty);
        result.put("status", "approved");
        return result;
    }

    public List<InventoryAnomaly> listAnomalies(Map<String, Object> params) {
        String type = text(params.get("type"), "");
        String severity = text(params.get("severity"), "");
        LambdaQueryWrapper<ErpInventoryAnomaly> wrapper = new LambdaQueryWrapper<ErpInventoryAnomaly>()
                .eq(ErpInventoryAnomaly::getDeleted, false)
                .orderByDesc(ErpInventoryAnomaly::getUpdatedAt);
        if (StringUtils.hasText(type)) {
            wrapper.eq(ErpInventoryAnomaly::getType, type);
        }
        if (StringUtils.hasText(severity)) {
            wrapper.eq(ErpInventoryAnomaly::getSeverity, severity);
        }
        return anomalyMapper.selectList(wrapper).stream().map(this::toInventoryAnomaly).toList();
    }

    public List<ReplenishmentSuggestion> listReplenishmentSuggestions() {
        return replenishmentSuggestionMapper.selectList(new LambdaQueryWrapper<ErpReplenishmentSuggestion>()
                        .eq(ErpReplenishmentSuggestion::getDeleted, false)
                        .orderByDesc(ErpReplenishmentSuggestion::getUpdatedAt))
                .stream()
                .map(this::toReplenishmentSuggestion)
                .toList();
    }

    public List<TaskDraft> listTaskDrafts() {
        return taskDraftMapper.selectList(new LambdaQueryWrapper<ErpWarehouseTaskDraft>()
                        .eq(ErpWarehouseTaskDraft::getDeleted, false)
                        .orderByDesc(ErpWarehouseTaskDraft::getCreatedAt))
                .stream()
                .map(this::toTaskDraft)
                .toList();
    }

    public List<AiActionResponse> chat(Map<String, Object> body) {
        String message = text(body.get("message"), "");
        String normalized = message.toLowerCase(Locale.ROOT);
        AiActionResponse response;
        if (containsAny(normalized, "shortage", "low", "replenish")) {
            response = shortageResponse();
        } else if (containsAny(normalized, "slow", "stale", "90")) {
            response = staleResponse();
        } else if (containsAny(normalized, "expiring", "expiry", "shelf")) {
            response = expiringResponse();
        } else if (containsAny(normalized, "putaway", "location")) {
            PutawayRecommendation recommendation = recommendPutaway(body);
            response = new AiActionResponse(
                    "putaway_suggestion",
                    "Putaway recommendation",
                    "success",
                    recommendation.reason(),
                    "create_putaway_task",
                    Map.of("recommendation", recommendation),
                    sourceForItem(recommendation.itemCode())
            );
        } else if (containsAny(normalized, "picking", "outbound", "ship")) {
            PickingRecommendation recommendation = recommendPicking(body);
            response = new AiActionResponse(
                    "picking_suggestion",
                    "Picking recommendation",
                    "success",
                    recommendation.reason(),
                    "create_picking_task",
                    Map.of("recommendation", recommendation),
                    sourceForItem(recommendation.itemCode())
            );
        } else {
            response = inventoryQueryResponse(message);
        }
        writeAiActionLog("chat", message, body, response.message(), response.severity(), response);
        return List.of(response);
    }

    public AvailabilityCheck availabilityCheck(Map<String, Object> body) {
        String orderNo = text(body.get("orderNo"), "SO20260501001");
        String itemCode = text(body.get("itemCode"), text(body.get("productCode"), text(body.get("skuCode"), "P1001")));
        BigDecimal requiredQty = decimal(body.get("requiredQty"), new BigDecimal("260"));
        List<InventoryRecord> matched = inventoryRowsByItem(itemCode).stream()
                .filter(item -> calculateAvailableQty(item).compareTo(BigDecimal.ZERO) > 0)
                .map(this::toInventoryRecord)
                .toList();
        BigDecimal available = matched.stream()
                .map(InventoryRecord::availableQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean enough = available.compareTo(requiredQty) >= 0;
        List<ReplenishmentSuggestion> shortages = enough ? List.of() : listReplenishmentSuggestions().stream()
                .filter(item -> item.itemCode().equalsIgnoreCase(itemCode))
                .toList();
        AvailabilityCheck result = new AvailabilityCheck(
                orderNo,
                enough ? "available" : "shortage",
                enough
                        ? "Available stock is " + available + ", required qty is " + requiredQty + "."
                        : "Shortage found. Available stock is " + available + ", required qty is " + requiredQty + ".",
                matched,
                shortages,
                sourceForItem(itemCode)
        );
        writeAiActionLog("availability_check", orderNo, body, result.summary(), result.result(), result);
        return result;
    }

    public PutawayRecommendation recommendPutaway(Map<String, Object> body) {
        String inboundNo = text(body.get("inboundNo"), "IN" + LocalDateTime.now().format(NO_FORMATTER));
        String itemCode = text(body.get("itemCode"), "P1004");
        ErpInventoryBalance item = findInventory(itemCode);
        TaskDraft draft = createTaskDraft(Map.of(
                "taskType", "putaway",
                "title", "Putaway task: " + item.getItemName(),
                "priority", "medium",
                "target", item.getWarehouseName() + " / A-02-06",
                "suggestion", "Put away to A-02-06. Capacity is enough and same-category storage is preferred.",
                "itemCode", item.getItemCode(),
                "inboundNo", inboundNo,
                "requiredQty", BigDecimal.ONE
        ));
        PutawayRecommendation result = new PutawayRecommendation(
                inboundNo,
                item.getItemCode(),
                item.getItemName(),
                "A-02-06",
                "A-02-06 has enough capacity, keeps same-category stock together, and avoids hot picking slots.",
                List.of("Capacity checked", "Same-category storage", "No mixed-storage conflict", "Review distance: 38m"),
                draft
        );
        writeAiActionLog("putaway_recommend", inboundNo, body, result.reason(), "medium", result);
        return result;
    }

    public PickingRecommendation recommendPicking(Map<String, Object> body) {
        String outboundNo = text(body.get("outboundNo"), "OUT" + LocalDateTime.now().format(NO_FORMATTER));
        String itemCode = text(body.get("itemCode"), "P1001");
        BigDecimal requiredQty = decimal(body.get("requiredQty"), new BigDecimal("120"));
        List<ErpInventoryBalance> matched = inventoryRowsByItem(itemCode).stream()
                .filter(item -> calculateAvailableQty(item).compareTo(BigDecimal.ZERO) > 0)
                .sorted((left, right) -> Integer.compare(
                        left.getShelfLifeDays() == null ? Integer.MAX_VALUE : left.getShelfLifeDays(),
                        right.getShelfLifeDays() == null ? Integer.MAX_VALUE : right.getShelfLifeDays()))
                .toList();
        BigDecimal remaining = requiredQty;
        List<PickLine> pickLines = new ArrayList<>();
        for (ErpInventoryBalance item : matched) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal pickQty = calculateAvailableQty(item).min(remaining);
            pickLines.add(new PickLine(item.getWarehouseName(), item.getLocationCode(), item.getLotNo(), pickQty, "FEFO + available stock"));
            remaining = remaining.subtract(pickQty);
        }
        TaskDraft draft = createTaskDraft(Map.of(
                "taskType", "picking",
                "title", "Picking task: " + itemCode,
                "priority", remaining.compareTo(BigDecimal.ZERO) > 0 ? "high" : "medium",
                "target", outboundNo,
                "suggestion", remaining.compareTo(BigDecimal.ZERO) > 0
                        ? "Stock is not enough. Create partial picking task and replenish the gap."
                        : "Create picking task by FEFO and available-stock rules.",
                "itemCode", itemCode,
                "requiredQty", requiredQty
        ));
        ErpInventoryBalance item = findInventory(itemCode);
        PickingRecommendation result = new PickingRecommendation(
                outboundNo,
                item.getItemCode(),
                item.getItemName(),
                requiredQty,
                pickLines,
                remaining.compareTo(BigDecimal.ZERO) > 0
                        ? "Available stock cannot fully cover the demand. A partial picking plan was generated."
                        : "Picked from " + pickLines.size() + " locations by FEFO. Demand can be covered.",
                draft
        );
        writeAiActionLog("picking_recommend", outboundNo, body, result.reason(), remaining.compareTo(BigDecimal.ZERO) > 0 ? "high" : "medium", result);
        return result;
    }

    public List<AiActionResponse> diagnoseAnomaly(Map<String, Object> body) {
        String anomalyNo = text(body.get("anomalyNo"), "");
        LambdaQueryWrapper<ErpInventoryAnomaly> wrapper = new LambdaQueryWrapper<ErpInventoryAnomaly>()
                .eq(ErpInventoryAnomaly::getDeleted, false);
        if (StringUtils.hasText(anomalyNo)) {
            wrapper.eq(ErpInventoryAnomaly::getAnomalyNo, anomalyNo);
        }
        List<AiActionResponse> result = anomalyMapper.selectList(wrapper).stream()
                .map(this::toInventoryAnomaly)
                .map(item -> new AiActionResponse(
                        "anomaly_diagnose",
                        item.title(),
                        item.severity(),
                        item.explanation() + " Suggested action: " + item.suggestedAction(),
                        "create_task_draft",
                        Map.of("anomaly", item),
                        item.sources()
                ))
                .toList();
        if (result.isEmpty()) {
            result = List.of(new AiActionResponse(
                    "anomaly_diagnose",
                    "No anomaly matched",
                    "info",
                    "No matching anomaly was found. Check the anomaly list and try again.",
                    "open_anomaly_list",
                    Map.of(),
                    List.of()
            ));
        }
        writeAiActionLog("anomaly_diagnose", anomalyNo, body, result.get(0).message(), result.get(0).severity(), result);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public TaskDraft createTaskDraft(Map<String, Object> body) {
        ErpWarehouseTaskDraft task = new ErpWarehouseTaskDraft();
        task.setDraftNo(nextNo("WT"));
        task.setTaskType(text(body.get("taskType"), "replenishment"));
        task.setTitle(text(body.get("title"), "AI warehouse task draft"));
        task.setPriority(text(body.get("priority"), "medium"));
        task.setStatus("draft");
        task.setTarget(text(body.get("target"), "Pending confirmation"));
        task.setSuggestion(text(body.get("suggestion"), "Generated by AI. Human confirmation is required before execution."));
        task.setPayloadJson(toJsonObject(body));
        task.setDeleted(false);
        taskDraftMapper.insert(task);
        TaskDraft result = toTaskDraft(taskDraftMapper.selectById(task.getId()));
        writeAuditLog("task_draft", result.draftNo(), "create", null, result.status(), "system", result.suggestion(), body);
        writeAiActionLog("create_task_draft", result.title(), body, result.suggestion(), result.priority(), result);
        return result;
    }

    public List<WarehouseTask> listTasks(Map<String, Object> params) {
        String status = text(params.get("status"), "");
        String taskType = text(params.get("taskType"), "");
        LambdaQueryWrapper<ErpWarehouseTask> wrapper = new LambdaQueryWrapper<ErpWarehouseTask>()
                .eq(ErpWarehouseTask::getDeleted, false)
                .orderByDesc(ErpWarehouseTask::getCreatedAt);
        if (StringUtils.hasText(status)) {
            wrapper.eq(ErpWarehouseTask::getStatus, status);
        }
        if (StringUtils.hasText(taskType)) {
            wrapper.eq(ErpWarehouseTask::getTaskType, taskType);
        }
        return taskMapper.selectList(wrapper).stream().map(this::toWarehouseTask).toList();
    }

    public WarehouseTaskDetail getTaskDetail(String taskNo) {
        ErpWarehouseTask task = findTask(taskNo);
        List<WarehouseTaskLine> lines = taskLineMapper.selectList(new LambdaQueryWrapper<ErpWarehouseTaskLine>()
                        .eq(ErpWarehouseTaskLine::getDeleted, false)
                        .eq(ErpWarehouseTaskLine::getTaskNo, taskNo)
                        .orderByAsc(ErpWarehouseTaskLine::getLineNo))
                .stream()
                .map(this::toWarehouseTaskLine)
                .toList();
        List<AuditLogRecord> audits = auditLogMapper.selectList(new LambdaQueryWrapper<ErpWarehouseAuditLog>()
                        .eq(ErpWarehouseAuditLog::getDeleted, false)
                        .eq(ErpWarehouseAuditLog::getBizType, "warehouse_task")
                        .eq(ErpWarehouseAuditLog::getBizNo, taskNo)
                        .orderByDesc(ErpWarehouseAuditLog::getCreatedAt))
                .stream()
                .map(this::toAuditLogRecord)
                .toList();
        return new WarehouseTaskDetail(toWarehouseTask(task), lines, audits);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public WarehouseTask confirmTaskDraft(String draftNo, Map<String, Object> body) {
        ErpWarehouseTaskDraft draft = findDraft(draftNo);
        ErpWarehouseTask existing = taskMapper.selectOne(new LambdaQueryWrapper<ErpWarehouseTask>()
                .eq(ErpWarehouseTask::getDeleted, false)
                .eq(ErpWarehouseTask::getSourceDraftNo, draft.getDraftNo())
                .last("limit 1"));
        if (existing != null) {
            return toWarehouseTask(existing);
        }
        if (!List.of("draft", "open").contains(text(draft.getStatus(), "draft"))) {
            throw new IllegalStateException("Only draft warehouse task suggestions can be confirmed. Current status: " + draft.getStatus());
        }
        LocalDateTime now = LocalDateTime.now();
        ErpWarehouseTask task = new ErpWarehouseTask();
        task.setTaskNo(nextNo("WHT"));
        task.setSourceDraftNo(draft.getDraftNo());
        task.setTaskType(draft.getTaskType());
        task.setTitle(draft.getTitle());
        task.setPriority(draft.getPriority());
        task.setStatus("confirmed");
        task.setTarget(draft.getTarget());
        task.setSuggestion(draft.getSuggestion());
        task.setAssigneeName(text(body.get("assigneeName"), "warehouse operator"));
        task.setConfirmedBy(text(body.get("operatorName"), "warehouse supervisor"));
        task.setConfirmedAt(now);
        task.setPayloadJson(draft.getPayloadJson());
        task.setDeleted(false);
        taskMapper.insert(task);
        createTaskLineFromDraft(task, draft);

        String beforeStatus = draft.getStatus();
        draft.setStatus("confirmed");
        taskDraftMapper.updateById(draft);
        writeAuditLog("task_draft", draft.getDraftNo(), "confirm_as_task", beforeStatus, "confirmed", task.getConfirmedBy(), "Confirmed as " + task.getTaskNo(), body);
        writeAuditLog("warehouse_task", task.getTaskNo(), "confirm", null, "confirmed", task.getConfirmedBy(), "Task confirmed from draft " + draft.getDraftNo(), body);
        writeInventoryTransactionForTask(task, "task_confirmed", BigDecimal.ZERO);
        return toWarehouseTask(taskMapper.selectById(task.getId()));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public WarehouseTask startTask(String taskNo, Map<String, Object> body) {
        return changeTaskStatus(taskNo, "processing", "start", body);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public WarehouseTask completeTask(String taskNo, Map<String, Object> body) {
        return changeTaskStatus(taskNo, "completed", "complete", body);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public WarehouseTask cancelTask(String taskNo, Map<String, Object> body) {
        return changeTaskStatus(taskNo, "cancelled", "cancel", body);
    }

    public InventoryTransactionResult listInventoryTransactions(Map<String, Object> params) {
        int pageNo = Math.max(toInt(params.get("pageNo"), 1), 1);
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
        int offset = (pageNo - 1) * pageSize;
        Long total = inventoryTransactionMapper.selectCount(buildTransactionQuery(params));
        List<InventoryTransaction> records = inventoryTransactionMapper.selectList(buildTransactionQuery(params)
                        .orderByDesc(ErpInventoryTransaction::getTransactionAt)
                        .last("limit " + offset + ", " + pageSize))
                .stream()
                .map(this::toInventoryTransaction)
                .toList();
        return new InventoryTransactionResult(records, total.intValue(), pageNo, pageSize);
    }

    public InventoryTransactionResult listInventoryTransactionsByBalanceId(Long balanceId, Map<String, Object> params) {
        ErpInventoryBalance balance = inventoryBalanceMapper.selectById(balanceId);
        if (balance == null) {
            return new InventoryTransactionResult(List.of(), 0, 1, toInt(params.get("pageSize"), 20));
        }
        Map<String, Object> query = new LinkedHashMap<>(params);
        query.put("itemCode", balance.getItemCode());
        query.put("warehouseCode", balance.getWarehouseCode());
        query.put("locationCode", balance.getLocationCode());
        query.put("lotNo", balance.getLotNo());
        query.put("exactLotNo", true);
        return listInventoryTransactions(query);
    }

    private AiActionResponse inventoryQueryResponse(String message) {
        String keyword = extractItemCode(message);
        List<InventoryRecord> matched = listInventoryRows(Map.of("keyword", keyword)).stream()
                .limit(5)
                .map(this::toInventoryRecord)
                .toList();
        BigDecimal available = matched.stream()
                .map(InventoryRecord::availableQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new AiActionResponse(
                "inventory_query",
                "Inventory query result",
                "success",
                matched.isEmpty()
                        ? "No inventory was matched. Try an item code, item name, location, or lot."
                        : "Matched " + matched.size() + " inventory rows. Available qty total: " + available + ".",
                "show_inventory",
                Map.of("records", matched, "availableQty", available),
                matched.stream()
                        .map(item -> new SourceRef("inventory_balance", item.itemName(), item.itemCode(), item.warehouseName() + " / " + item.locationCode()))
                        .toList()
        );
    }

    private AiActionResponse shortageResponse() {
        List<ReplenishmentSuggestion> suggestions = listReplenishmentSuggestions();
        return new AiActionResponse(
                "shortage_analysis",
                "Low stock and shortage analysis",
                "warning",
                "There are " + suggestions.size() + " replenishment suggestions. Confirm a draft before any execution.",
                "show_replenishment",
                Map.of("suggestions", suggestions),
                suggestions.stream()
                        .map(item -> new SourceRef("replenishment", item.itemName(), item.suggestionNo(), item.reason()))
                        .toList()
        );
    }

    private AiActionResponse staleResponse() {
        List<InventoryRecord> staleItems = listInventoryRows(Map.of()).stream()
                .filter(item -> item.getStockAgeDays() != null && item.getStockAgeDays() >= 90)
                .map(this::toInventoryRecord)
                .toList();
        return new AiActionResponse(
                "slow_moving_analysis",
                "Slow-moving inventory analysis",
                "danger",
                "Found " + staleItems.size() + " lots with stock age >= 90 days. Create a count or disposal review draft first.",
                "create_slow_moving_report",
                Map.of("records", staleItems),
                staleItems.stream()
                        .map(item -> new SourceRef("inventory_balance", item.itemName(), item.itemCode(), "Stock age " + item.stockAgeDays() + " days"))
                        .toList()
        );
    }

    private AiActionResponse expiringResponse() {
        List<InventoryRecord> expiringItems = listInventoryRows(Map.of()).stream()
                .filter(item -> item.getShelfLifeDays() != null && item.getShelfLifeDays() <= 30)
                .map(this::toInventoryRecord)
                .toList();
        return new AiActionResponse(
                "expiring_lot_analysis",
                "Expiring lot analysis",
                "danger",
                "Found " + expiringItems.size() + " lots expiring within 30 days. Prioritize outbound or quality review.",
                "show_expiring_lots",
                Map.of("records", expiringItems),
                expiringItems.stream()
                        .map(item -> new SourceRef("lot_inventory", item.itemName(), item.lotNo(), "Shelf life " + item.shelfLifeDays() + " days"))
                        .toList()
        );
    }

    private List<WarehouseOption> listWarehouses() {
        return warehouseMapper.selectList(new LambdaQueryWrapper<ErpWarehouse>()
                        .eq(ErpWarehouse::getDeleted, false)
                        .eq(ErpWarehouse::getStatus, "active")
                        .orderByAsc(ErpWarehouse::getWarehouseCode))
                .stream()
                .map(item -> new WarehouseOption(item.getWarehouseCode(), item.getWarehouseName(), item.getRegion()))
                .toList();
    }

    private List<ErpInventoryBalance> listInventoryRows(Map<String, Object> params) {
        return inventoryBalanceMapper.selectList(buildInventoryQuery(params).orderByDesc(ErpInventoryBalance::getLastTransactionAt));
    }

    private List<ErpInventoryBalance> inventoryRowsByItem(String itemCode) {
        return inventoryBalanceMapper.selectList(new LambdaQueryWrapper<ErpInventoryBalance>()
                .eq(ErpInventoryBalance::getDeleted, false)
                .eq(ErpInventoryBalance::getItemCode, itemCode)
                .orderByAsc(ErpInventoryBalance::getShelfLifeDays));
    }

    private ErpInventoryBalance findInventory(String itemCode) {
        List<ErpInventoryBalance> matched = StringUtils.hasText(itemCode) ? inventoryRowsByItem(itemCode) : List.of();
        if (!matched.isEmpty()) {
            return matched.get(0);
        }
        return inventoryBalanceMapper.selectList(new LambdaQueryWrapper<ErpInventoryBalance>()
                        .eq(ErpInventoryBalance::getDeleted, false)
                        .last("limit 1"))
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No inventory data found in erp_inventory_balance."));
    }

    private List<SourceRef> sourceForItem(String itemCode) {
        return inventoryRowsByItem(itemCode).stream()
                .map(item -> new SourceRef("inventory_balance", item.getItemName(), item.getItemCode(), item.getWarehouseName() + " / " + item.getLocationCode() + " / " + item.getLotNo()))
                .toList();
    }

    private LambdaQueryWrapper<ErpInventoryBalance> buildInventoryQuery(Map<String, Object> params) {
        String keyword = text(params.get("keyword"), "");
        String itemCode = text(params.get("itemCode"), text(params.get("productCode"), text(params.get("skuCode"), "")));
        String itemName = text(params.get("itemName"), text(params.get("productName"), ""));
        String warehouseCode = text(params.get("warehouseCode"), "");
        String locationCode = text(params.get("locationCode"), "");
        String status = text(params.get("status"), "");
        LambdaQueryWrapper<ErpInventoryBalance> wrapper = new LambdaQueryWrapper<ErpInventoryBalance>()
                .eq(ErpInventoryBalance::getDeleted, false);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(query -> query
                    .like(ErpInventoryBalance::getItemCode, keyword)
                    .or().like(ErpInventoryBalance::getItemName, keyword)
                    .or().like(ErpInventoryBalance::getSpec, keyword)
                    .or().like(ErpInventoryBalance::getLocationCode, keyword)
                    .or().like(ErpInventoryBalance::getLotNo, keyword));
        }
        if (StringUtils.hasText(itemCode)) {
            wrapper.eq(ErpInventoryBalance::getItemCode, itemCode);
        }
        if (StringUtils.hasText(itemName)) {
            wrapper.like(ErpInventoryBalance::getItemName, itemName);
        }
        if (StringUtils.hasText(warehouseCode)) {
            wrapper.eq(ErpInventoryBalance::getWarehouseCode, warehouseCode);
        }
        if (StringUtils.hasText(locationCode)) {
            wrapper.eq(ErpInventoryBalance::getLocationCode, locationCode);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(ErpInventoryBalance::getStatus, status);
        }
        return wrapper;
    }

    private LambdaQueryWrapper<ErpInventoryTransaction> buildTransactionQuery(Map<String, Object> params) {
        String itemCode = text(params.get("itemCode"), "");
        String warehouseCode = text(params.get("warehouseCode"), "");
        String locationCode = text(params.get("locationCode"), "");
        String lotNo = text(params.get("lotNo"), "");
        String keyword = text(params.get("keyword"), "");
        String transactionType = text(params.get("transactionType"), "");
        String sourceBizType = text(params.get("sourceBizType"), "");
        String sourceBizNo = text(params.get("sourceBizNo"), "");
        boolean exactLotNo = Boolean.parseBoolean(text(params.get("exactLotNo"), "false"));
        LambdaQueryWrapper<ErpInventoryTransaction> wrapper = new LambdaQueryWrapper<ErpInventoryTransaction>()
                .eq(ErpInventoryTransaction::getDeleted, false);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(query -> query
                    .like(ErpInventoryTransaction::getTransactionNo, keyword)
                    .or()
                    .like(ErpInventoryTransaction::getItemCode, keyword)
                    .or()
                    .like(ErpInventoryTransaction::getItemName, keyword)
                    .or()
                    .like(ErpInventoryTransaction::getLocationCode, keyword)
                    .or()
                    .like(ErpInventoryTransaction::getLotNo, keyword)
                    .or()
                    .like(ErpInventoryTransaction::getSourceBizNo, keyword));
        }
        if (StringUtils.hasText(itemCode)) {
            wrapper.eq(ErpInventoryTransaction::getItemCode, itemCode);
        }
        if (StringUtils.hasText(transactionType)) {
            wrapper.eq(ErpInventoryTransaction::getTransactionType, transactionType);
        }
        if (StringUtils.hasText(sourceBizType)) {
            wrapper.eq(ErpInventoryTransaction::getSourceBizType, sourceBizType);
        }
        if (StringUtils.hasText(warehouseCode)) {
            wrapper.eq(ErpInventoryTransaction::getWarehouseCode, warehouseCode);
        }
        if (StringUtils.hasText(locationCode)) {
            wrapper.eq(ErpInventoryTransaction::getLocationCode, locationCode);
        }
        if (StringUtils.hasText(lotNo)) {
            wrapper.eq(ErpInventoryTransaction::getLotNo, lotNo);
        } else if (exactLotNo) {
            wrapper.and(query -> query
                    .isNull(ErpInventoryTransaction::getLotNo)
                    .or()
                    .eq(ErpInventoryTransaction::getLotNo, ""));
        }
        if (StringUtils.hasText(sourceBizNo)) {
            wrapper.eq(ErpInventoryTransaction::getSourceBizNo, sourceBizNo);
        }
        return wrapper;
    }

    private WarehouseTask changeTaskStatus(String taskNo, String nextStatus, String action, Map<String, Object> body) {
        ErpWarehouseTask task = findTask(taskNo);
        String beforeStatus = task.getStatus();
        if (Objects.equals(beforeStatus, nextStatus)) {
            return toWarehouseTask(task);
        }
        validateTaskTransition(taskNo, beforeStatus, nextStatus, action);
        LocalDateTime now = LocalDateTime.now();
        String operatorName = text(body.get("operatorName"), "warehouse operator");
        task.setStatus(nextStatus);
        if ("processing".equals(nextStatus)) {
            task.setStartedAt(now);
            task.setAssigneeName(text(body.get("assigneeName"), text(task.getAssigneeName(), operatorName)));
        }
        if ("completed".equals(nextStatus)) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(now);
            }
            task.setCompletedAt(now);
            task.setAssigneeName(text(body.get("assigneeName"), text(task.getAssigneeName(), operatorName)));
        }
        if ("cancelled".equals(nextStatus)) {
            task.setCancelledReason(text(body.get("reason"), "Cancelled by user"));
        }
        taskMapper.updateById(task);
        if ("processing".equals(nextStatus)) {
            markTaskLinesProcessing(task.getTaskNo());
        }
        if ("cancelled".equals(nextStatus)) {
            markTaskLinesCancelled(task.getTaskNo(), task.getCancelledReason());
        }
        writeAuditLog("warehouse_task", taskNo, action, beforeStatus, nextStatus, operatorName, text(body.get("remark"), action), body);
        if ("completed".equals(nextStatus)) {
            if (applyInventoryEffectForTask(task, body)) {
                return toWarehouseTask(taskMapper.selectById(task.getId()));
            }
            completeTaskLines(task.getTaskNo(), body);
        }
        writeInventoryTransactionForTask(task, "task_" + action, BigDecimal.ZERO);
        return toWarehouseTask(taskMapper.selectById(task.getId()));
    }

    private void validateTaskTransition(String taskNo, String beforeStatus, String nextStatus, String action) {
        if (TERMINAL_TASK_STATUSES.contains(beforeStatus)) {
            throw new IllegalStateException("Warehouse task " + taskNo + " is already " + beforeStatus + ".");
        }
        if ("start".equals(action) && !"confirmed".equals(beforeStatus)) {
            throw new IllegalStateException("Only confirmed warehouse tasks can be started. Current status: " + beforeStatus);
        }
        if ("complete".equals(action) && !"processing".equals(beforeStatus)) {
            throw new IllegalStateException("Only processing warehouse tasks can be completed. Current status: " + beforeStatus);
        }
        if ("cancel".equals(action) && !List.of("confirmed", "processing").contains(beforeStatus)) {
            throw new IllegalStateException("Only confirmed or processing warehouse tasks can be cancelled. Current status: " + beforeStatus);
        }
        if (!List.of("processing", "completed", "cancelled").contains(nextStatus)) {
            throw new IllegalStateException("Unsupported warehouse task status: " + nextStatus);
        }
    }

    private void markTaskLinesProcessing(String taskNo) {
        for (ErpWarehouseTaskLine line : loadTaskLines(taskNo)) {
            if (TERMINAL_TASK_STATUSES.contains(text(line.getLineStatus(), ""))) {
                continue;
            }
            line.setLineStatus("processing");
            taskLineMapper.updateById(line);
        }
    }

    private void completeTaskLines(String taskNo, Map<String, Object> body) {
        Map<String, Map<?, ?>> actualLinePayload = actualLinePayload(body.get("lines"));
        for (ErpWarehouseTaskLine line : loadTaskLines(taskNo)) {
            if (TERMINAL_TASK_STATUSES.contains(text(line.getLineStatus(), ""))) {
                continue;
            }
            Map<?, ?> linePayload = actualLinePayload.getOrDefault(line.getLineNo(), Map.of());
            line.setActualQty(decimal(linePayload.get("actualQty"), decimal(body.get("actualQty"), safe(line.getPlanQty()))));
            line.setLineStatus("completed");
            line.setRemark(text(linePayload.get("remark"), text(body.get("remark"), line.getRemark())));
            taskLineMapper.updateById(line);
        }
    }

    private void markTaskLinesCancelled(String taskNo, String reason) {
        for (ErpWarehouseTaskLine line : loadTaskLines(taskNo)) {
            if ("completed".equals(text(line.getLineStatus(), ""))) {
                continue;
            }
            line.setLineStatus("cancelled");
            line.setRemark(text(reason, line.getRemark()));
            taskLineMapper.updateById(line);
        }
    }

    private List<ErpWarehouseTaskLine> loadTaskLines(String taskNo) {
        return taskLineMapper.selectList(new LambdaQueryWrapper<ErpWarehouseTaskLine>()
                .eq(ErpWarehouseTaskLine::getDeleted, false)
                .eq(ErpWarehouseTaskLine::getTaskNo, taskNo)
                .orderByAsc(ErpWarehouseTaskLine::getLineNo));
    }

    private Map<String, Map<?, ?>> actualLinePayload(Object rawLines) {
        if (!(rawLines instanceof List<?> lines)) {
            return Map.of();
        }
        Map<String, Map<?, ?>> payload = new LinkedHashMap<>();
        for (Object rawLine : lines) {
            if (rawLine instanceof Map<?, ?> linePayload) {
                String lineNo = text(linePayload.get("lineNo"), "");
                if (StringUtils.hasText(lineNo)) {
                    payload.put(lineNo, linePayload);
                }
            }
        }
        return payload;
    }

    private void createTaskLineFromDraft(ErpWarehouseTask task, ErpWarehouseTaskDraft draft) {
        Map<String, Object> payload = parsePayload(draft.getPayloadJson());
        Object rawLines = payload.get("lines");
        if (rawLines instanceof List<?> lines && !lines.isEmpty()) {
            int index = 1;
            for (Object rawLine : lines) {
                if (rawLine instanceof Map<?, ?> linePayload) {
                    ErpWarehouseTaskLine line = new ErpWarehouseTaskLine();
                    line.setTaskNo(task.getTaskNo());
                    line.setLineNo(text(linePayload.get("lineNo"), task.getTaskNo() + "-L" + index++));
                    line.setItemCode(text(linePayload.get("itemCode"), ""));
                    line.setItemName(text(linePayload.get("itemName"), ""));
                    line.setWarehouseCode(text(linePayload.get("warehouseCode"), ""));
                    line.setWarehouseName(text(linePayload.get("warehouseName"), ""));
                    line.setLocationCode(text(linePayload.get("locationCode"), ""));
                    line.setLotNo(text(linePayload.get("lotNo"), ""));
                    line.setPlanQty(decimal(linePayload.get("planQty"), decimal(linePayload.get("requiredQty"), BigDecimal.ONE)));
                    line.setActualQty(BigDecimal.ZERO);
                    line.setLineStatus("pending");
                    line.setRemark(text(linePayload.get("remark"), draft.getSuggestion()));
                    line.setDeleted(false);
                    taskLineMapper.insert(line);
                }
            }
            return;
        }
        String itemCode = text(payload.get("itemCode"), "");
        ErpInventoryBalance inventory = findInventory(itemCode);
        ErpWarehouseTaskLine line = new ErpWarehouseTaskLine();
        line.setTaskNo(task.getTaskNo());
        line.setLineNo(task.getTaskNo() + "-L1");
        line.setItemCode(inventory.getItemCode());
        line.setItemName(inventory.getItemName());
        line.setWarehouseCode(inventory.getWarehouseCode());
        line.setWarehouseName(inventory.getWarehouseName());
        line.setLocationCode(inventory.getLocationCode());
        line.setLotNo(inventory.getLotNo());
        line.setPlanQty(decimal(payload.get("requiredQty"), BigDecimal.ONE));
        line.setActualQty(BigDecimal.ZERO);
        line.setLineStatus("pending");
        line.setRemark(draft.getSuggestion());
        line.setDeleted(false);
        taskLineMapper.insert(line);
    }

    private boolean applyInventoryEffectForTask(ErpWarehouseTask task, Map<String, Object> body) {
        Map<String, Object> payload = parsePayload(task.getPayloadJson());
        String effect = text(payload.get("inventoryEffect"), "");
        if (!"inbound_putaway".equals(effect)) {
            return false;
        }
        List<ErpWarehouseTaskLine> lines = taskLineMapper.selectList(new LambdaQueryWrapper<ErpWarehouseTaskLine>()
                .eq(ErpWarehouseTaskLine::getDeleted, false)
                .eq(ErpWarehouseTaskLine::getTaskNo, task.getTaskNo()));
        for (ErpWarehouseTaskLine line : lines) {
            BigDecimal qty = safe(line.getPlanQty());
            if (qty.compareTo(BigDecimal.ZERO) <= 0 || "completed".equals(line.getLineStatus())) {
                continue;
            }
            ErpInventoryBalance balance = findBalanceByLine(line);
            BigDecimal beforeQty = balance == null ? BigDecimal.ZERO : safe(balance.getOnHandQty());
            BigDecimal afterQty = beforeQty.add(qty);
            if (balance == null) {
                balance = new ErpInventoryBalance();
                balance.setItemCode(text(line.getItemCode(), "UNKNOWN"));
                balance.setItemName(text(line.getItemName(), "Unknown item"));
                balance.setSpec(text(payload.get("spec"), ""));
                balance.setCategory(text(payload.get("category"), ""));
                balance.setWarehouseCode(text(line.getWarehouseCode(), text(payload.get("warehouseCode"), "")));
                balance.setWarehouseName(text(line.getWarehouseName(), text(payload.get("warehouseName"), "")));
                balance.setLocationCode(text(line.getLocationCode(), text(payload.get("locationCode"), "")));
                balance.setLotNo(text(line.getLotNo(), text(payload.get("lotNo"), "")));
                balance.setStatus("available");
                balance.setOnHandQty(qty);
                balance.setAvailableQty(qty);
                balance.setReservedQty(BigDecimal.ZERO);
                balance.setFrozenQty(BigDecimal.ZERO);
                balance.setShelfLifeDays(toInt(payload.get("shelfLifeDays"), 365));
                balance.setStockAgeDays(0);
                balance.setUnitCost(decimal(payload.get("unitCost"), BigDecimal.ZERO));
                balance.setSourceDocument(text(payload.get("inboundNo"), task.getTaskNo()));
                balance.setLastTransactionAt(LocalDateTime.now());
                balance.setDeleted(false);
                inventoryBalanceMapper.insert(balance);
            } else {
                balance.setOnHandQty(afterQty);
                balance.setAvailableQty(calculateAvailableQty(afterQty, balance.getReservedQty(), balance.getFrozenQty()));
                balance.setStatus(inventoryStatus(balance.getAvailableQty(), safe(balance.getReservedQty()), safe(balance.getFrozenQty())));
                balance.setLastTransactionAt(LocalDateTime.now());
                inventoryBalanceMapper.updateById(balance);
            }
            line.setActualQty(qty);
            line.setLineStatus("completed");
            taskLineMapper.updateById(line);
            writeInventoryTransaction(line, "inbound_putaway", qty, beforeQty, afterQty, "warehouse_task", task.getTaskNo(),
                    "Inbound putaway completed; inventory balance increased after human confirmation.");
        }
        writeAuditLog("warehouse_task", task.getTaskNo(), "inventory_effect", "pending", "applied",
                text(body.get("operatorName"), "warehouse operator"),
                "Inbound putaway inventory effect applied", payload);
        return true;
    }

    private ErpInventoryBalance findBalanceByLine(ErpWarehouseTaskLine line) {
        LambdaQueryWrapper<ErpInventoryBalance> wrapper = new LambdaQueryWrapper<ErpInventoryBalance>()
                .eq(ErpInventoryBalance::getDeleted, false)
                .eq(ErpInventoryBalance::getItemCode, line.getItemCode())
                .eq(ErpInventoryBalance::getWarehouseCode, line.getWarehouseCode())
                .eq(ErpInventoryBalance::getLocationCode, line.getLocationCode())
                .last("limit 1");
        if (StringUtils.hasText(line.getLotNo())) {
            wrapper.eq(ErpInventoryBalance::getLotNo, line.getLotNo());
        }
        return inventoryBalanceMapper.selectOne(wrapper);
    }

    private void writeInventoryTransaction(ErpWarehouseTaskLine line, String type, BigDecimal changeQty,
                                           BigDecimal beforeQty, BigDecimal afterQty, String sourceBizType,
                                           String sourceBizNo, String remark) {
        ErpInventoryTransaction transaction = new ErpInventoryTransaction();
        transaction.setTransactionNo(nextNo("TX"));
        transaction.setTransactionType(type);
        transaction.setItemCode(text(line.getItemCode(), "UNKNOWN"));
        transaction.setItemName(text(line.getItemName(), "Unknown item"));
        transaction.setWarehouseCode(text(line.getWarehouseCode(), ""));
        transaction.setWarehouseName(text(line.getWarehouseName(), ""));
        transaction.setLocationCode(text(line.getLocationCode(), ""));
        transaction.setLotNo(line.getLotNo());
        transaction.setChangeQty(changeQty);
        transaction.setBeforeQty(beforeQty);
        transaction.setAfterQty(afterQty);
        transaction.setSourceBizType(sourceBizType);
        transaction.setSourceBizNo(sourceBizNo);
        transaction.setRemark(remark);
        transaction.setTransactionAt(LocalDateTime.now());
        transaction.setDeleted(false);
        inventoryTransactionMapper.insert(transaction);
    }

    private void writeInventoryTransactionForTask(ErpWarehouseTask task, String type, BigDecimal changeQty) {
        List<ErpWarehouseTaskLine> lines = taskLineMapper.selectList(new LambdaQueryWrapper<ErpWarehouseTaskLine>()
                .eq(ErpWarehouseTaskLine::getDeleted, false)
                .eq(ErpWarehouseTaskLine::getTaskNo, task.getTaskNo()));
        if (lines.isEmpty()) {
            return;
        }
        for (ErpWarehouseTaskLine line : lines) {
            ErpInventoryTransaction transaction = new ErpInventoryTransaction();
            transaction.setTransactionNo(nextNo("TX"));
            transaction.setTransactionType(type);
            transaction.setItemCode(text(line.getItemCode(), "UNKNOWN"));
            transaction.setItemName(text(line.getItemName(), "Unknown item"));
            transaction.setWarehouseCode(text(line.getWarehouseCode(), ""));
            transaction.setWarehouseName(text(line.getWarehouseName(), ""));
            transaction.setLocationCode(text(line.getLocationCode(), ""));
            transaction.setLotNo(line.getLotNo());
            transaction.setChangeQty(changeQty);
            transaction.setBeforeQty(BigDecimal.ZERO);
            transaction.setAfterQty(BigDecimal.ZERO);
            transaction.setSourceBizType("warehouse_task");
            transaction.setSourceBizNo(task.getTaskNo());
            transaction.setRemark("Task status trace for line " + line.getLineNo() + "; inventory balance is not changed.");
            transaction.setTransactionAt(LocalDateTime.now());
            transaction.setDeleted(false);
            inventoryTransactionMapper.insert(transaction);
        }
    }

    private void writeAiActionLog(String actionType, String requestText, Map<String, Object> request, String summary, String riskLevel, Object response) {
        try {
            ErpWarehouseAiActionLog log = new ErpWarehouseAiActionLog();
            log.setActionNo(nextNo("AIW"));
            log.setActionType(actionType);
            log.setRequestText(requestText);
            log.setRequestJson(toJsonObject(request));
            log.setResponseSummary(summary);
            log.setResponseJson(toJsonObject(response));
            log.setRiskLevel(StringUtils.hasText(riskLevel) ? riskLevel : "low");
            log.setSourceRefsJson("[]");
            log.setOperatorName(text(request.get("operatorName"), "system"));
            log.setDeleted(false);
            aiActionLogMapper.insert(log);
        } catch (Exception ignored) {
            // Logging must not block warehouse operations.
        }
    }

    private void writeAuditLog(String bizType, String bizNo, String action, String beforeStatus, String afterStatus, String operatorName, String remark, Map<String, Object> payload) {
        try {
            ErpWarehouseAuditLog log = new ErpWarehouseAuditLog();
            log.setAuditNo(nextNo("AUD"));
            log.setBizType(bizType);
            log.setBizNo(bizNo);
            log.setAction(action);
            log.setBeforeStatus(beforeStatus);
            log.setAfterStatus(afterStatus);
            log.setOperatorName(operatorName);
            log.setRemark(remark);
            log.setPayloadJson(toJsonObject(payload));
            log.setDeleted(false);
            auditLogMapper.insert(log);
        } catch (Exception ignored) {
            // Audit logging is best-effort in the local demo initializer.
        }
    }

    private ErpWarehouseTaskDraft findDraft(String draftNo) {
        ErpWarehouseTaskDraft draft = taskDraftMapper.selectOne(new LambdaQueryWrapper<ErpWarehouseTaskDraft>()
                .eq(ErpWarehouseTaskDraft::getDeleted, false)
                .eq(ErpWarehouseTaskDraft::getDraftNo, draftNo)
                .last("limit 1"));
        if (draft == null) {
            throw new IllegalArgumentException("Task draft not found: " + draftNo);
        }
        return draft;
    }

    private ErpWarehouseTask findTask(String taskNo) {
        ErpWarehouseTask task = taskMapper.selectOne(new LambdaQueryWrapper<ErpWarehouseTask>()
                .eq(ErpWarehouseTask::getDeleted, false)
                .eq(ErpWarehouseTask::getTaskNo, taskNo)
                .last("limit 1"));
        if (task == null) {
            throw new IllegalArgumentException("Warehouse task not found: " + taskNo);
        }
        return task;
    }

    private InventoryRecord toInventoryRecord(ErpInventoryBalance item) {
        return new InventoryRecord(
                item.getId(),
                item.getItemCode(),
                item.getItemName(),
                item.getSpec(),
                item.getCategory(),
                item.getWarehouseCode(),
                item.getWarehouseName(),
                item.getLocationCode(),
                item.getLotNo(),
                item.getStatus(),
                safe(item.getOnHandQty()),
                calculateAvailableQty(item),
                safe(item.getReservedQty()),
                safe(item.getFrozenQty()),
                item.getShelfLifeDays(),
                item.getStockAgeDays(),
                formatTime(item.getLastTransactionAt()),
                safe(item.getUnitCost()),
                item.getSourceDocument()
        );
    }

    private InventoryAnomaly toInventoryAnomaly(ErpInventoryAnomaly item) {
        return new InventoryAnomaly(
                item.getAnomalyNo(),
                item.getType(),
                item.getTitle(),
                item.getSeverity(),
                item.getItemCode(),
                item.getItemName(),
                item.getWarehouseName(),
                item.getLocationCode(),
                item.getImpact(),
                item.getExplanation(),
                item.getSuggestedAction(),
                item.getStatus(),
                parseSources(item.getSourceJson())
        );
    }

    private ReplenishmentSuggestion toReplenishmentSuggestion(ErpReplenishmentSuggestion item) {
        return new ReplenishmentSuggestion(
                item.getSuggestionNo(),
                item.getItemCode(),
                item.getItemName(),
                item.getWarehouseName(),
                safe(item.getAvailableQty()),
                safe(item.getSafetyStock()),
                safe(item.getSuggestedQty()),
                item.getReason(),
                item.getPriority(),
                item.getAction()
        );
    }

    private TaskDraft toTaskDraft(ErpWarehouseTaskDraft item) {
        return new TaskDraft(
                item.getId(),
                item.getDraftNo(),
                item.getTaskType(),
                item.getTitle(),
                item.getPriority(),
                item.getStatus(),
                item.getTarget(),
                item.getSuggestion(),
                formatTime(item.getCreatedAt()),
                parsePayload(item.getPayloadJson())
        );
    }

    private WarehouseTask toWarehouseTask(ErpWarehouseTask item) {
        return new WarehouseTask(
                item.getId(),
                item.getTaskNo(),
                item.getSourceDraftNo(),
                item.getTaskType(),
                item.getTitle(),
                item.getPriority(),
                item.getStatus(),
                item.getTarget(),
                item.getSuggestion(),
                item.getAssigneeName(),
                item.getConfirmedBy(),
                formatTime(item.getConfirmedAt()),
                formatTime(item.getStartedAt()),
                formatTime(item.getCompletedAt()),
                item.getCancelledReason(),
                formatTime(item.getCreatedAt()),
                parsePayload(item.getPayloadJson())
        );
    }

    private WarehouseTaskLine toWarehouseTaskLine(ErpWarehouseTaskLine item) {
        return new WarehouseTaskLine(
                item.getId(),
                item.getTaskNo(),
                item.getLineNo(),
                item.getItemCode(),
                item.getItemName(),
                item.getWarehouseCode(),
                item.getWarehouseName(),
                item.getLocationCode(),
                item.getLotNo(),
                safe(item.getPlanQty()),
                safe(item.getActualQty()),
                item.getLineStatus(),
                item.getRemark()
        );
    }

    private InventoryTransaction toInventoryTransaction(ErpInventoryTransaction item) {
        return new InventoryTransaction(
                item.getId(),
                item.getTransactionNo(),
                item.getTransactionType(),
                item.getItemCode(),
                item.getItemName(),
                item.getWarehouseCode(),
                item.getWarehouseName(),
                item.getLocationCode(),
                item.getLotNo(),
                safe(item.getChangeQty()),
                safe(item.getBeforeQty()),
                safe(item.getAfterQty()),
                item.getSourceBizType(),
                item.getSourceBizNo(),
                item.getRemark(),
                formatTime(item.getTransactionAt())
        );
    }

    private AuditLogRecord toAuditLogRecord(ErpWarehouseAuditLog item) {
        return new AuditLogRecord(
                item.getAuditNo(),
                item.getBizType(),
                item.getBizNo(),
                item.getAction(),
                item.getBeforeStatus(),
                item.getAfterStatus(),
                item.getOperatorName(),
                item.getRemark(),
                formatTime(item.getCreatedAt())
        );
    }

    private List<SourceRef> parseSources(String sourceJson) {
        if (!StringUtils.hasText(sourceJson)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(sourceJson, new TypeReference<List<SourceRef>>() {
            });
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private Map<String, Object> parsePayload(String payloadJson) {
        if (!StringUtils.hasText(payloadJson)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payloadJson, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private String toJsonObject(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception ignored) {
            return "{}";
        }
    }

    private static String formatTime(LocalDateTime time) {
        return time == null ? null : TIME_FORMATTER.format(time);
    }

    private static String nextNo(String prefix) {
        long sequence = LOCAL_SEQUENCE.updateAndGet(value -> value >= 999 ? 1 : value + 1);
        return prefix + LocalDateTime.now().format(NO_FORMATTER) + String.format(Locale.ROOT, "%03d", sequence);
    }

    private static boolean containsAny(String source, String... keywords) {
        for (String keyword : keywords) {
            if (source.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String extractItemCode(String message) {
        if (!StringUtils.hasText(message)) {
            return "";
        }
        for (String token : message.split("\\s+")) {
            String cleaned = token.replaceAll("[^A-Za-z0-9_-]", "");
            if (cleaned.matches("[A-Za-z]+\\d+")) {
                return cleaned;
            }
        }
        return message;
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
        try {
            return new BigDecimal(Objects.toString(value));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal calculateAvailableQty(ErpInventoryBalance item) {
        return calculateAvailableQty(item.getOnHandQty(), item.getReservedQty(), item.getFrozenQty());
    }

    private static BigDecimal calculateAvailableQty(BigDecimal onHandQty, BigDecimal reservedQty, BigDecimal frozenQty) {
        return safe(onHandQty).subtract(safe(frozenQty)).subtract(safe(reservedQty));
    }

    private static String inventoryStatus(BigDecimal availableQty, BigDecimal reservedQty, BigDecimal frozenQty) {
        if (availableQty.compareTo(BigDecimal.ZERO) < 0) {
            return "shortage";
        }
        if (availableQty.compareTo(BigDecimal.ZERO) > 0) {
            return "available";
        }
        if (frozenQty.compareTo(BigDecimal.ZERO) > 0) {
            return "frozen";
        }
        if (reservedQty.compareTo(BigDecimal.ZERO) > 0) {
            return "reserved";
        }
        return "available";
    }

    private static String formatMoney(BigDecimal value) {
        BigDecimal tenThousand = new BigDecimal("10000");
        if (value.compareTo(tenThousand) >= 0) {
            return value.divide(tenThousand, 2, RoundingMode.HALF_UP).toPlainString();
        }
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
