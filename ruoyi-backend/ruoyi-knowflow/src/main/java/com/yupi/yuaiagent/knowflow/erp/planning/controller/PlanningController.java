package com.yupi.yuaiagent.knowflow.erp.planning.controller;

import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AiExplanation;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AdjustmentHistory;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AiSuggestion;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.LockRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OrderPoolItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanVersion;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanningOrderQuery;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanningRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishDrafts;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishResult;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ReadinessResult;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.SchedulePlan;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.TaskMoveRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.service.PlanningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/planning")
@Tag(name = "ERP 排产计划", description = "订单池、齐套检查、排程甘特图、人工调整、AI 解释和发布确认")
public class PlanningController {

    @Resource
    private PlanningService planningService;

    @Operation(summary = "待排订单池")
    @GetMapping("/orders")
    public List<OrderPoolItem> listOrders(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String workshop,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String readiness) {
        return planningService.listOrders(new PlanningOrderQuery(keyword, workshop, priority, readiness));
    }

    @Operation(summary = "从销售订单草稿推入订单池")
    @PostMapping("/orders/from-sales-draft/{draftId}")
    public List<OrderPoolItem> pushSalesDraftToOrderPool(@PathVariable Long draftId) {
        return planningService.pushSalesDraftToOrderPool(draftId);
    }

    @Operation(summary = "齐套与瓶颈检查")
    @PostMapping("/readiness-check")
    public ReadinessResult checkReadiness(@RequestBody PlanningRequest request) {
        return planningService.checkReadiness(request);
    }

    @Operation(summary = "生成初版排产方案")
    @PostMapping("/generate")
    public SchedulePlan generate(@RequestBody PlanningRequest request) {
        return planningService.generatePlan(request);
    }

    @Operation(summary = "排产方案详情")
    @GetMapping("/plans/{planId}")
    public SchedulePlan getPlan(@PathVariable String planId) {
        return planningService.getPlan(planId);
    }

    @Operation(summary = "人工调整并复算")
    @PostMapping("/plans/{planId}/adjust")
    public SchedulePlan adjust(@PathVariable String planId, @RequestBody PlanningRequest request) {
        return planningService.adjustPlan(planId, request);
    }

    @Operation(summary = "调整历史")
    @GetMapping("/plans/{planId}/adjustments")
    public List<AdjustmentHistory> listAdjustments(@PathVariable String planId) {
        return planningService.listAdjustments(planId);
    }

    @Operation(summary = "撤销最近一次调整")
    @PostMapping("/plans/{planId}/undo")
    public SchedulePlan undo(@PathVariable String planId) {
        return planningService.undoLastAdjustment(planId);
    }

    @Operation(summary = "锁定或解锁工序任务")
    @PostMapping("/plans/{planId}/lock")
    public SchedulePlan lock(@PathVariable String planId, @RequestBody LockRequest request) {
        return planningService.lockTask(planId, request);
    }

    @Operation(summary = "方案版本快照")
    @GetMapping("/plans/{planId}/versions")
    public List<PlanVersion> listVersions(@PathVariable String planId) {
        return planningService.listVersions(planId);
    }

    @Operation(summary = "拖拽移动排产任务")
    @PostMapping("/plans/{planId}/tasks/{taskId}/move")
    public SchedulePlan moveTask(
            @PathVariable String planId,
            @PathVariable String taskId,
            @RequestBody TaskMoveRequest request) {
        return planningService.moveTask(planId, taskId, request);
    }

    @Operation(summary = "AI 排程流式追问")
    @GetMapping(value = "/plans/{planId}/ai/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamAiChat(
            @PathVariable String planId,
            @RequestParam String message) {
        return planningService.streamAiChat(planId, message);
    }

    @Operation(summary = "AI 建议列表")
    @GetMapping("/plans/{planId}/ai/suggestions")
    public List<AiSuggestion> listAiSuggestions(@PathVariable String planId) {
        return planningService.listAiSuggestions(planId);
    }

    @Operation(summary = "采纳 AI 建议")
    @PostMapping("/plans/{planId}/ai/suggestions/{id}/accept")
    public SchedulePlan acceptAiSuggestion(@PathVariable String planId, @PathVariable Long id) {
        return planningService.acceptAiSuggestion(planId, id);
    }

    @Operation(summary = "忽略 AI 建议")
    @PostMapping("/plans/{planId}/ai/suggestions/{id}/ignore")
    public AiSuggestion ignoreAiSuggestion(@PathVariable String planId, @PathVariable Long id) {
        return planningService.updateAiSuggestionStatus(planId, id, "ignored");
    }

    @Operation(summary = "发布生产计划")
    @PostMapping("/plans/{planId}/publish")
    public PublishResult publish(@PathVariable String planId) {
        return planningService.publish(planId);
    }

    @Operation(summary = "查询发布草稿")
    @GetMapping("/plans/{planId}/publish-drafts")
    public PublishDrafts listPublishDrafts(@PathVariable String planId) {
        return planningService.listPublishDrafts(planId);
    }

}
