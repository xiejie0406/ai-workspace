package com.yupi.yuaiagent.knowflow.erp.aitask.controller;

import com.yupi.yuaiagent.knowflow.erp.aitask.service.ErpAiTaskCenterService;
import com.yupi.yuaiagent.knowflow.erp.aitask.service.ErpAiTaskCenterService.AiTaskAuditLogView;
import com.yupi.yuaiagent.knowflow.erp.aitask.service.ErpAiTaskCenterService.AiTaskDetail;
import com.yupi.yuaiagent.knowflow.erp.aitask.service.ErpAiTaskCenterService.AiTaskListResponse;
import com.yupi.yuaiagent.knowflow.erp.aitask.service.ErpAiTaskCenterService.AiTaskRetryResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/ai-tasks")
@Tag(name = "ERP AI 任务中心")
public class ErpAiTaskCenterController {

    private final ErpAiTaskCenterService erpAiTaskCenterService;

    public ErpAiTaskCenterController(ErpAiTaskCenterService erpAiTaskCenterService) {
        this.erpAiTaskCenterService = erpAiTaskCenterService;
    }

    @Operation(summary = "AI 任务中心列表")
    @GetMapping
    public AiTaskListResponse listTasks(@RequestParam(required = false) String taskType,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Boolean failedOnly) {
        return erpAiTaskCenterService.listTasks(taskType, status, Boolean.TRUE.equals(failedOnly));
    }

    @Operation(summary = "AI 任务详情")
    @GetMapping("/{taskType}/{taskId}")
    public AiTaskDetail getTaskDetail(@PathVariable String taskType, @PathVariable Long taskId) {
        return erpAiTaskCenterService.getTaskDetail(taskType, taskId);
    }

    @Operation(summary = "重试失败 AI 任务")
    @PostMapping("/{taskType}/{taskId}/retry")
    public AiTaskRetryResult retryTask(@PathVariable String taskType, @PathVariable Long taskId) {
        return erpAiTaskCenterService.retryTask(taskType, taskId);
    }

    @Operation(summary = "AI 任务审计日志")
    @GetMapping("/audit-logs")
    public List<AiTaskAuditLogView> listAuditLogs(@RequestParam(required = false) String taskType,
                                                  @RequestParam(required = false) Long taskId) {
        return erpAiTaskCenterService.listAuditLogs(taskType, taskId);
    }
}
