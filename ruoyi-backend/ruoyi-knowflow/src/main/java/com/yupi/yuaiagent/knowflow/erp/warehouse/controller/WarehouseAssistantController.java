package com.yupi.yuaiagent.knowflow.erp.warehouse.controller;

import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AiActionResponse;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AvailabilityCheck;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryAnomaly;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryListResult;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryRecord;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.InventoryTransactionResult;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.PickingRecommendation;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.PutawayRecommendation;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.ReplenishmentSuggestion;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.TaskDraft;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseDashboard;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseTask;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.WarehouseTaskDetail;
import com.yupi.yuaiagent.knowflow.erp.warehouse.service.WarehouseAssistantService;
import com.yupi.yuaiagent.knowflow.erp.warehouse.service.WarehouseCountService;
import com.yupi.yuaiagent.knowflow.erp.warehouse.service.WarehouseProductionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping({"/knowflow/erp-ai/warehouse", "/knowflow/erp/warehouse", "/knowflow/erp/inventory"})
@Tag(name = "ERP AI Warehouse Assistant", description = "Inventory query, anomaly diagnosis, task drafts, formal tasks, and audit traces.")
public class WarehouseAssistantController {

    @Resource
    private WarehouseAssistantService warehouseAssistantService;

    @Resource
    private WarehouseProductionService warehouseProductionService;

    @Resource
    private WarehouseCountService warehouseCountService;

    @Operation(summary = "Warehouse dashboard")
    @GetMapping("/dashboard")
    public WarehouseDashboard dashboard() {
        return warehouseAssistantService.dashboard();
    }

    @Operation(summary = "Inventory query")
    @GetMapping("/inventory")
    public InventoryListResult listInventory(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listInventory(params);
    }

    @Operation(summary = "Inventory ledger balances")
    @GetMapping({"/inventory/balances", "/balances"})
    public InventoryListResult listInventoryBalances(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listInventory(params);
    }

    @Operation(summary = "Inventory ledger balance detail")
    @GetMapping({"/inventory/balances/{balanceId}", "/balances/{balanceId}"})
    public InventoryRecord getInventoryBalance(@PathVariable Long balanceId) {
        return warehouseAssistantService.getInventoryBalance(balanceId);
    }

    @Operation(summary = "Available quantity query for quote and order pool")
    @GetMapping({"/inventory/available-quantity", "/available-quantity"})
    public Map<String, Object> availableQuantity(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.availableQuantity(params);
    }

    @Operation(summary = "Availability check for quote and order pool")
    @PostMapping({"/ai/availability-check", "/availability-check"})
    public AvailabilityCheck availabilityCheck(@RequestBody Map<String, Object> body) {
        return warehouseAssistantService.availabilityCheck(body);
    }

    @Operation(summary = "Inventory anomalies")
    @GetMapping("/anomalies")
    public List<InventoryAnomaly> listAnomalies(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listAnomalies(params);
    }

    @Operation(summary = "Replenishment suggestions")
    @GetMapping("/replenishment-suggestions")
    public List<ReplenishmentSuggestion> listReplenishmentSuggestions() {
        return warehouseAssistantService.listReplenishmentSuggestions();
    }

    @Operation(summary = "Warehouse task drafts")
    @GetMapping("/task-drafts")
    public List<TaskDraft> listTaskDrafts() {
        return warehouseAssistantService.listTaskDrafts();
    }

    @Operation(summary = "AI warehouse chat")
    @PostMapping("/ai/chat")
    public List<AiActionResponse> chat(@RequestBody Map<String, Object> body) {
        return warehouseAssistantService.chat(body);
    }

    @Operation(summary = "Picking recommendation")
    @PostMapping("/ai/picking-recommend")
    public PickingRecommendation recommendPicking(@RequestBody Map<String, Object> body) {
        return warehouseAssistantService.recommendPicking(body);
    }

    @Operation(summary = "Anomaly diagnosis")
    @PostMapping("/ai/anomaly-diagnose")
    public List<AiActionResponse> diagnoseAnomaly(@RequestBody Map<String, Object> body) {
        return warehouseAssistantService.diagnoseAnomaly(body);
    }

    @Operation(summary = "Create warehouse task draft")
    @PostMapping("/ai/task-drafts")
    public TaskDraft createTaskDraft(@RequestBody Map<String, Object> body) {
        return warehouseAssistantService.createTaskDraft(body);
    }

    @Operation(summary = "Formal warehouse tasks")
    @GetMapping("/tasks")
    public List<WarehouseTask> listTasks(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listTasks(params);
    }

    @Operation(summary = "Formal warehouse task detail")
    @GetMapping("/tasks/{taskNo}")
    public WarehouseTaskDetail getTaskDetail(@PathVariable String taskNo) {
        return warehouseAssistantService.getTaskDetail(taskNo);
    }

    @Operation(summary = "Confirm draft as formal task")
    @PostMapping("/task-drafts/{draftNo}/confirm")
    public WarehouseTask confirmTaskDraft(@PathVariable String draftNo, @RequestBody Map<String, Object> body) {
        return warehouseAssistantService.confirmTaskDraft(draftNo, body);
    }

    @Operation(summary = "Start warehouse task")
    @PostMapping("/tasks/{taskNo}/start")
    public WarehouseTask startTask(@PathVariable String taskNo, @RequestBody Map<String, Object> body) {
        return warehouseAssistantService.startTask(taskNo, body);
    }

    @Operation(summary = "Complete warehouse task")
    @PostMapping("/tasks/{taskNo}/complete")
    public WarehouseTask completeTask(@PathVariable String taskNo, @RequestBody Map<String, Object> body) {
        return warehouseAssistantService.completeTask(taskNo, body);
    }

    @Operation(summary = "Cancel warehouse task")
    @PostMapping("/tasks/{taskNo}/cancel")
    public WarehouseTask cancelTask(@PathVariable String taskNo, @RequestBody Map<String, Object> body) {
        return warehouseAssistantService.cancelTask(taskNo, body);
    }

    @Operation(summary = "Inventory transactions")
    @GetMapping("/inventory-transactions")
    public InventoryTransactionResult listInventoryTransactions(@RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listInventoryTransactions(params);
    }

    @Operation(summary = "Inventory balance transactions")
    @GetMapping("/inventory/{balanceId}/transactions")
    public InventoryTransactionResult listInventoryTransactionsByBalanceId(
            @PathVariable Long balanceId,
            @RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listInventoryTransactionsByBalanceId(balanceId, params);
    }

    @Operation(summary = "Inventory ledger balance transactions")
    @GetMapping({"/inventory/balances/{balanceId}/transactions", "/balances/{balanceId}/transactions"})
    public InventoryTransactionResult listInventoryBalanceTransactions(
            @PathVariable Long balanceId,
            @RequestParam Map<String, Object> params) {
        return warehouseAssistantService.listInventoryTransactionsByBalanceId(balanceId, params);
    }

    @Operation(summary = "Minimal confirmed inventory adjustment")
    @PostMapping({"/inventory/balances/{balanceId}/adjust", "/balances/{balanceId}/adjust"})
    public Map<String, Object> minimalInventoryAdjustment(
            @PathVariable Long balanceId,
            @RequestBody Map<String, Object> body) {
        return warehouseAssistantService.minimalInventoryAdjustment(balanceId, body);
    }

    @Operation(summary = "Production inbound orders")
    @GetMapping("/inbound-orders")
    public List<Map<String, Object>> listInboundOrders(@RequestParam Map<String, Object> params) {
        return warehouseProductionService.listInboundOrders(params);
    }

    @Operation(summary = "Create production inbound order")
    @PostMapping("/inbound-orders")
    public Map<String, Object> createInboundOrder(@RequestBody Map<String, Object> body) {
        return warehouseProductionService.createInboundOrder(body);
    }

    @Operation(summary = "Receive inbound order")
    @PostMapping("/inbound-orders/{inboundNo}/receive")
    public Map<String, Object> receiveInboundOrder(@PathVariable String inboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.receiveInboundOrder(inboundNo, body);
    }

    @Operation(summary = "Inbound quality check")
    @PostMapping("/inbound-orders/{inboundNo}/quality-check")
    public Map<String, Object> qualityCheckInboundOrder(@PathVariable String inboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.qualityCheckInboundOrder(inboundNo, body);
    }

    @Operation(summary = "Production putaway recommendation")
    @PostMapping("/inbound-orders/{inboundNo}/putaway-recommend")
    public Map<String, Object> recommendInboundPutaway(@PathVariable String inboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.recommendInboundPutaway(inboundNo, body);
    }

    @Operation(summary = "Production outbound orders")
    @GetMapping("/outbound-orders")
    public List<Map<String, Object>> listOutboundOrders(@RequestParam Map<String, Object> params) {
        return warehouseProductionService.listOutboundOrders(params);
    }

    @Operation(summary = "Create production outbound order")
    @PostMapping("/outbound-orders")
    public Map<String, Object> createOutboundOrder(@RequestBody Map<String, Object> body) {
        return warehouseProductionService.createOutboundOrder(body);
    }

    @Operation(summary = "Production outbound availability check")
    @PostMapping("/outbound-orders/{outboundNo}/availability-check")
    public Map<String, Object> checkOutboundAvailability(@PathVariable String outboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.checkOutboundAvailability(outboundNo, body);
    }

    @Operation(summary = "Allocate outbound inventory")
    @PostMapping("/outbound-orders/{outboundNo}/allocate")
    public Map<String, Object> allocateOutboundOrder(@PathVariable String outboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.allocateOutboundOrder(outboundNo, body);
    }

    @Operation(summary = "Production picking recommendation")
    @PostMapping("/outbound-orders/{outboundNo}/picking-recommend")
    public Map<String, Object> recommendOutboundPicking(@PathVariable String outboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.recommendOutboundPicking(outboundNo, body);
    }

    @Operation(summary = "Ship outbound order")
    @PostMapping("/outbound-orders/{outboundNo}/ship")
    public Map<String, Object> shipOutboundOrder(@PathVariable String outboundNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.shipOutboundOrder(outboundNo, body);
    }

    @Operation(summary = "Create inventory adjustment draft")
    @PostMapping("/inventory-adjustments")
    public Map<String, Object> createInventoryAdjustment(@RequestBody Map<String, Object> body) {
        return warehouseProductionService.createInventoryAdjustment(body);
    }

    @Operation(summary = "Submit inventory adjustment approval")
    @PostMapping("/inventory-adjustments/{adjustmentNo}/submit")
    public Map<String, Object> submitInventoryAdjustment(@PathVariable String adjustmentNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.submitInventoryAdjustment(adjustmentNo, body);
    }

    @Operation(summary = "Warehouse approvals")
    @GetMapping("/approvals")
    public List<Map<String, Object>> listApprovals(@RequestParam Map<String, Object> params) {
        return warehouseProductionService.listApprovals(params);
    }

    @Operation(summary = "Warehouse approval detail")
    @GetMapping("/approvals/{approvalNo}")
    public Map<String, Object> getApprovalDetail(@PathVariable String approvalNo) {
        return warehouseProductionService.getApprovalDetail(approvalNo);
    }

    @Operation(summary = "Approve or reject warehouse approval")
    @PostMapping("/approvals/{approvalNo}/decide")
    public Map<String, Object> decideApproval(@PathVariable String approvalNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.decideApproval(approvalNo, body);
    }

    @Operation(summary = "Run warehouse anomaly scan")
    @PostMapping("/anomaly-scans/run")
    public Map<String, Object> runAnomalyScan(@RequestBody Map<String, Object> body) {
        return warehouseProductionService.runAnomalyScan(body);
    }

    @Operation(summary = "Warehouse anomaly scan runs")
    @GetMapping("/anomaly-scans")
    public List<Map<String, Object>> listAnomalyScanRuns(@RequestParam Map<String, Object> params) {
        return warehouseProductionService.listAnomalyScanRuns(params);
    }

    @Operation(summary = "Close warehouse anomaly")
    @PostMapping("/anomalies/{anomalyNo}/close")
    public Map<String, Object> closeAnomaly(@PathVariable String anomalyNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.closeAnomaly(anomalyNo, body);
    }

    @Operation(summary = "AI action logs")
    @GetMapping("/ai-actions")
    public List<Map<String, Object>> listAiActions(@RequestParam Map<String, Object> params) {
        return warehouseProductionService.listAiActions(params);
    }

    @Operation(summary = "AI action feedback")
    @PostMapping("/ai-actions/{actionNo}/feedback")
    public Map<String, Object> feedbackAiAction(@PathVariable String actionNo, @RequestBody Map<String, Object> body) {
        return warehouseProductionService.feedbackAiAction(actionNo, body);
    }

    @Operation(summary = "AI action metrics")
    @GetMapping("/ai-actions/metrics")
    public Map<String, Object> aiActionMetrics() {
        return warehouseProductionService.aiActionMetrics();
    }

    @Operation(summary = "Inventory count plans")
    @GetMapping("/count-plans")
    public List<Map<String, Object>> listCountPlans(
            @RequestParam Map<String, Object> params,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.listCountPlans(withUser(headers, params));
    }

    @Operation(summary = "Create inventory count plan")
    @PostMapping("/count-plans")
    public Map<String, Object> createCountPlan(
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.createCountPlan(withUser(headers, body));
    }

    @Operation(summary = "Publish inventory count plan")
    @PostMapping("/count-plans/{planNo}/publish")
    public Map<String, Object> publishCountPlan(
            @PathVariable String planNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.publishCountPlan(planNo, withUser(headers, body));
    }

    @Operation(summary = "Inventory count tasks")
    @GetMapping("/count-tasks")
    public List<Map<String, Object>> listCountTasks(
            @RequestParam Map<String, Object> params,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.listCountTasks(withUser(headers, params));
    }

    @Operation(summary = "Start inventory count task")
    @PostMapping("/count-tasks/{taskNo}/start")
    public Map<String, Object> startCountTask(
            @PathVariable String taskNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.startCountTask(taskNo, withUser(headers, body));
    }

    @Operation(summary = "Submit inventory count task")
    @PostMapping("/count-tasks/{taskNo}/submit")
    public Map<String, Object> submitCountTask(
            @PathVariable String taskNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.submitCountTask(taskNo, withUser(headers, body));
    }

    @Operation(summary = "Submit inventory recount task")
    @PostMapping("/count-tasks/{taskNo}/recount")
    public Map<String, Object> submitRecountTask(
            @PathVariable String taskNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.submitRecountTask(taskNo, withUser(headers, body));
    }

    @Operation(summary = "AI count variance analysis")
    @PostMapping("/count-plans/{planNo}/variance/analyze")
    public Map<String, Object> analyzeCountVariance(
            @PathVariable String planNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.analyzeCountVariance(planNo, withUser(headers, body));
    }

    @Operation(summary = "Create count variance adjustment approvals")
    @PostMapping("/count-plans/{planNo}/adjustments")
    public Map<String, Object> createCountAdjustments(
            @PathVariable String planNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.createCountAdjustments(planNo, withUser(headers, body));
    }

    @Operation(summary = "Complete inventory count plan")
    @PostMapping("/count-plans/{planNo}/complete")
    public Map<String, Object> completeCountPlan(
            @PathVariable String planNo,
            @RequestBody Map<String, Object> body,
            @RequestHeader Map<String, String> headers) {
        return warehouseCountService.completeCountPlan(planNo, withUser(headers, body));
    }

    @Operation(summary = "Inventory count report")
    @GetMapping("/count-plans/{planNo}/report")
    public Map<String, Object> countReport(@PathVariable String planNo) {
        return warehouseCountService.countReport(planNo);
    }

    @Operation(summary = "Inventory count variance reasons")
    @GetMapping("/count-reasons")
    public List<Map<String, Object>> listCountReasons() {
        return warehouseCountService.listVarianceReasons();
    }

    private Map<String, Object> withUser(Map<String, String> headers, Map<String, Object> payload) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (payload != null) {
            result.putAll(payload);
        }
        putIfPresent(result, "userId", firstHeader(headers, "x-user-id", "user-id"));
        putIfPresent(result, "userName", firstHeader(headers, "x-user-name", "user-name"));
        putIfPresent(result, "userRoles", firstHeader(headers, "x-user-roles", "user-roles"));
        putIfPresent(result, "requestId", firstHeader(headers, "x-request-id", "request-id"));
        result.putIfAbsent("userId", "warehouse-supervisor");
        result.putIfAbsent("userName", result.getOrDefault("operatorName", "warehouse supervisor"));
        return result;
    }

    private void putIfPresent(Map<String, Object> target, String key, String value) {
        if (value != null && !value.isBlank()) {
            target.put(key, value);
        }
    }

    private String firstHeader(Map<String, String> headers, String... names) {
        for (String name : names) {
            String value = headers.get(name);
            if (value == null) {
                value = headers.get(name.toLowerCase());
            }
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
