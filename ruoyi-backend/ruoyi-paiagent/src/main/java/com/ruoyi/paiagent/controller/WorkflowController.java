package com.ruoyi.paiagent.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.dto.WorkflowRequest;
import com.ruoyi.paiagent.dto.WorkflowResponse;
import com.ruoyi.paiagent.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 工作流管理控制器
 */
@Tag(name = "工作流管理接口")
@RestController("paiagentWorkflowController")
@RequestMapping("/paiagent/workflows")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class WorkflowController {
    
    @Autowired
    private WorkflowService workflowService;
    
    @Operation(summary = "创建工作流")
    @Log(title="PaiAgent工作流", businessType=BusinessType.INSERT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:add')")
    public Result<WorkflowResponse> createWorkflow(@Valid @RequestBody WorkflowRequest request) {
        WorkflowResponse response = workflowService.createWorkflow(request);
        return Result.success(response);
    }
    
    @Operation(summary = "更新工作流")
    @Log(title="PaiAgent工作流", businessType=BusinessType.UPDATE, isSaveRequestData=false, isSaveResponseData=false)
    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:edit')")
    public Result<WorkflowResponse> updateWorkflow(@PathVariable Long id, @Valid @RequestBody WorkflowRequest request) {
        WorkflowResponse response = workflowService.updateWorkflow(id, request);
        return Result.success(response);
    }
    
    @Operation(summary = "删除工作流")
    @Log(title="PaiAgent工作流", businessType=BusinessType.DELETE, isSaveRequestData=false, isSaveResponseData=false)
    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:remove')")
    public Result<Void> deleteWorkflow(@PathVariable Long id) {
        workflowService.deleteWorkflow(id);
        return Result.success();
    }
    
    @Operation(summary = "获取工作流详情")
    @GetMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:query')")
    public Result<WorkflowResponse> getWorkflow(@PathVariable Long id) {
        WorkflowResponse response = workflowService.getWorkflowById(id);
        return Result.success(response);
    }
    
    @Operation(summary = "查询工作流列表")
    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:list')")
    public Result<List<WorkflowResponse>> listWorkflows() {
        List<WorkflowResponse> list = workflowService.listWorkflows();
        return Result.success(list);
    }
}
