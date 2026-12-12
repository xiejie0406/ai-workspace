package com.yupi.yuaiagent.knowflow.erp.product.controller;

import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiFeedbackSample;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductChangeRequest;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductMergeTask;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductParserJob;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityRule;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductVersion;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductGovernanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp-ai/item")
@Tag(name = "ERP AI 商品主数据治理", description = "商品助手第四阶段：治理、版本、变更、合并、评测运营")
public class ProductGovernanceController {

    @Resource
    private ProductGovernanceService productGovernanceService;

    @Operation(summary = "商品主数据治理驾驶舱")
    @GetMapping("/governance/dashboard")
    public Map<String, Object> dashboard() {
        return productGovernanceService.dashboard();
    }

    @Operation(summary = "触发商品质量扫描")
    @PostMapping("/governance/scan")
    public Map<String, Object> scanQuality(@RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.scanQuality();
    }

    @Operation(summary = "商品变更单列表")
    @GetMapping("/change-requests")
    public List<ProductChangeRequest> listChangeRequests(@RequestParam Map<String, Object> params) {
        return productGovernanceService.listChangeRequests(params);
    }

    @Operation(summary = "商品变更单详情")
    @GetMapping("/change-requests/{id}")
    public Map<String, Object> getChangeRequest(@PathVariable Long id) {
        return productGovernanceService.getChangeRequest(id);
    }

    @Operation(summary = "创建商品变更单")
    @PostMapping("/products/{productId}/change-requests")
    public ProductChangeRequest createChangeRequest(@PathVariable Long productId,
                                                    @RequestBody Map<String, Object> body) {
        return productGovernanceService.createChangeRequest(productId, body);
    }

    @Operation(summary = "提交商品变更单审批")
    @PostMapping("/change-requests/{id}/submit")
    public ProductChangeRequest submitChangeRequest(@PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.submitChangeRequest(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "审批通过商品变更单")
    @PostMapping("/change-requests/{id}/approve")
    public ProductChangeRequest approveChangeRequest(@PathVariable Long id,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.approveChangeRequest(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "驳回商品变更单")
    @PostMapping("/change-requests/{id}/reject")
    public ProductChangeRequest rejectChangeRequest(@PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.rejectChangeRequest(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "发布商品变更单")
    @PostMapping("/change-requests/{id}/publish")
    public Map<String, Object> publishChangeRequest(@PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.publishChangeRequest(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "扫描历史重复商品并生成合并任务")
    @PostMapping("/merge-tasks/scan")
    public Map<String, Object> scanMergeTasks(@RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.scanMergeTasks(body == null ? Map.of() : body);
    }

    @Operation(summary = "商品合并任务列表")
    @GetMapping("/merge-tasks")
    public List<ProductMergeTask> listMergeTasks(@RequestParam Map<String, Object> params) {
        return productGovernanceService.listMergeTasks(params);
    }

    @Operation(summary = "审批商品合并任务")
    @PostMapping("/merge-tasks/{id}/approve")
    public ProductMergeTask approveMergeTask(@PathVariable Long id,
                                             @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.approveMergeTask(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "执行商品合并任务")
    @PostMapping("/merge-tasks/{id}/execute")
    public ProductMergeTask executeMergeTask(@PathVariable Long id,
                                             @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.executeMergeTask(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "忽略商品合并任务")
    @PostMapping("/merge-tasks/{id}/ignore")
    public ProductMergeTask ignoreMergeTask(@PathVariable Long id,
                                            @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.ignoreMergeTask(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "AI 反馈样本列表")
    @GetMapping("/ai-feedback")
    public List<ProductAiFeedbackSample> listFeedbackSamples(@RequestParam Map<String, Object> params) {
        return productGovernanceService.listFeedbackSamples(params);
    }

    @Operation(summary = "写入 AI 反馈样本")
    @PostMapping("/ai-feedback")
    public ProductAiFeedbackSample createFeedbackSample(@RequestBody Map<String, Object> body) {
        return productGovernanceService.createFeedbackSample(body);
    }

    @Operation(summary = "标记 AI 反馈样本为金标")
    @PostMapping("/ai-feedback/{id}/golden")
    public ProductAiFeedbackSample markFeedbackGolden(@PathVariable Long id,
                                                      @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.markFeedbackGolden(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "商品 AI 反馈指标")
    @GetMapping("/ai-feedback/metrics")
    public Map<String, Object> feedbackMetrics() {
        return productGovernanceService.feedbackMetrics();
    }

    @Operation(summary = "商品解析任务列表")
    @GetMapping("/parser-jobs")
    public List<ProductParserJob> listParserJobs(@RequestParam Map<String, Object> params) {
        return productGovernanceService.listParserJobs(params);
    }

    @Operation(summary = "商品解析任务详情")
    @GetMapping("/parser-jobs/{id}")
    public Map<String, Object> getParserJob(@PathVariable Long id) {
        return productGovernanceService.getParserJob(id);
    }

    @Operation(summary = "重试商品解析任务")
    @PostMapping("/parser-jobs/{id}/retry")
    public ProductParserJob retryParserJob(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.retryParserJob(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "切换解析器并重试")
    @PostMapping("/parser-jobs/{id}/switch-parser")
    public ProductParserJob switchParser(@PathVariable Long id,
                                         @RequestBody(required = false) Map<String, Object> body) {
        return productGovernanceService.switchParser(id, body == null ? Map.of() : body);
    }
}
