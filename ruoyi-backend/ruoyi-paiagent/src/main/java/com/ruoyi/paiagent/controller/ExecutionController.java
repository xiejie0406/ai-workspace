package com.ruoyi.paiagent.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.dto.ExecutionEvent;
import com.ruoyi.paiagent.dto.ExecutionRequest;
import com.ruoyi.paiagent.dto.ExecutionResponse;
import com.ruoyi.paiagent.dto.ExecutionSnapshotResponse;
import com.ruoyi.paiagent.dto.ExecutionVariableResponse;
import com.ruoyi.paiagent.dto.ResumeExecutionRequest;
import com.ruoyi.paiagent.engine.EngineSelector;
import com.ruoyi.paiagent.engine.WorkflowExecutor;
import com.ruoyi.paiagent.engine.WorkflowEngine;
import com.ruoyi.paiagent.entity.ExecutionRecord;
import com.ruoyi.paiagent.entity.ExecutionSnapshot;
import com.ruoyi.paiagent.entity.ExecutionVariable;
import com.ruoyi.paiagent.entity.Workflow;
import com.ruoyi.paiagent.mapper.ExecutionRecordMapper;
import com.ruoyi.paiagent.mapper.ExecutionSnapshotMapper;
import com.ruoyi.paiagent.mapper.ExecutionVariableMapper;
import com.ruoyi.paiagent.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Slf4j
@Tag(name = "工作流执行接口")
@RestController("paiagentExecutionController")
@RequestMapping("/paiagent/workflows")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class ExecutionController {
    
    @Autowired
    private WorkflowService workflowService;
    
    @Autowired
    private EngineSelector engineSelector;

    @Autowired
    private ExecutionRecordMapper executionRecordMapper;

    @Autowired
    private ExecutionSnapshotMapper executionSnapshotMapper;

    @Autowired
    private ExecutionVariableMapper executionVariableMapper;
    
    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("paiagentExecutionPool")
    private java.util.concurrent.Executor executionPool;

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    
    @Operation(summary = "执行工作流")
    @Log(title="PaiAgent流程执行", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/execute")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:run')")
    public Result<ExecutionResponse> executeWorkflow(@PathVariable Long id, @Valid @RequestBody ExecutionRequest request) {
        Workflow workflow = workflowService.getById(id);
        if (workflow == null) {
            return Result.error("工作流不存在");
        }
        
        try {
            // 使用引擎选择器选择合适的执行引擎
            WorkflowExecutor executor = engineSelector.selectEngine(workflow);
            ExecutionResponse response = executor.execute(workflow, request.getInputData());
            return Result.success(response);
        } catch (Exception e) {
            return Result.error("工作流执行失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取工作流最近一次执行记录")
    @GetMapping("/{id}/executions/latest")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:query')")
    public Result<ExecutionResponse> getLatestExecution(@PathVariable Long id) {
        Workflow workflow = workflowService.getById(id);
        if (workflow == null) {
            return Result.error("工作流不存在");
        }

        LambdaQueryWrapper<ExecutionRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExecutionRecord::getFlowId, id)
               .orderByDesc(ExecutionRecord::getId)
               .last("LIMIT 1");

        ExecutionRecord record = executionRecordMapper.selectOne(wrapper);
        if (record == null) {
            return Result.success(null);
        }

        ExecutionResponse response = new ExecutionResponse();
        response.setExecutionId(record.getId());
        response.setStatus(record.getStatus());
        response.setInputData(record.getInputData());
        response.setOutputData(record.getOutputData());
        response.setDuration(record.getDuration());
        response.setErrorMessage(record.getErrorMessage());
        response.setNodeResults(parseNodeResults(record.getNodeResults()));
        return Result.success(response);
    }

    @Operation(summary = "获取执行节点快照")
    @GetMapping("/{id}/executions/{executionId}/snapshots")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:query')")
    public Result<List<ExecutionSnapshotResponse>> getExecutionSnapshots(@PathVariable Long id,
                                                                         @PathVariable Long executionId) {
        if (workflowService.getById(id) == null) throw new IllegalArgumentException("工作流不存在");
        ExecutionRecord record = executionRecordMapper.selectById(executionId);
        if (record == null || !id.equals(record.getFlowId())) {
            return Result.error("执行记录不存在");
        }

        List<ExecutionSnapshot> snapshots = executionSnapshotMapper.selectByExecutionId(executionId);
        List<ExecutionSnapshotResponse> responses = new ArrayList<>();
        for (ExecutionSnapshot snapshot : snapshots) {
            responses.add(toSnapshotResponse(snapshot));
        }
        return Result.success(responses);
    }

    @Operation(summary = "获取执行变量")
    @GetMapping("/{id}/executions/{executionId}/variables")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:query')")
    public Result<List<ExecutionVariableResponse>> getExecutionVariables(@PathVariable Long id,
                                                                         @PathVariable Long executionId) {
        if (workflowService.getById(id) == null) throw new IllegalArgumentException("工作流不存在");
        ExecutionRecord record = executionRecordMapper.selectById(executionId);
        if (record == null || !id.equals(record.getFlowId())) {
            return Result.error("执行记录不存在");
        }

        List<ExecutionVariable> variables = executionVariableMapper.selectByExecutionId(executionId);
        List<ExecutionVariableResponse> responses = new ArrayList<>();
        for (ExecutionVariable variable : variables) {
            responses.add(toVariableResponse(variable));
        }
        return Result.success(responses);
    }

    @Operation(summary = "从断点继续执行工作流")
    @Log(title="PaiAgent流程执行", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/executions/{executionId}/resume")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:resume')")
    public Result<ExecutionResponse> resumeExecution(@PathVariable Long id,
                                                     @PathVariable Long executionId,
                                                     @RequestBody(required = false) ResumeExecutionRequest request) {
        Workflow workflow = workflowService.getById(id);
        if (workflow == null) {
            return Result.error("工作流不存在");
        }

        try {
            WorkflowExecutor executor = engineSelector.selectEngine(workflow);
            if (!(executor instanceof WorkflowEngine workflowEngine)) {
                return Result.error("当前执行引擎暂不支持断点续执行");
            }
            ExecutionResponse response = workflowEngine.resumeExecution(workflow, executionId, request, null);
            return Result.success(response);
        } catch (Exception e) {
            log.error("断点续执行失败", e);
            return Result.error("断点续执行失败: " + e.getMessage());
        }
    }
    
    @Operation(summary = "实时执行工作流(SSE)")
    @Log(title="PaiAgent流程执行", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping(value = "/{id}/execute/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:run')")
    public SseEmitter executeWorkflowStream(@PathVariable Long id, @Valid @RequestBody ExecutionRequest request) {
        String inputData = request.getInputData();
        Workflow authorizedWorkflow = workflowService.getById(id);
        if (authorizedWorkflow == null) throw new IllegalArgumentException("工作流不存在");
        SseEmitter emitter = new SseEmitter(300000L);
        String emitterId = id + "_" + System.currentTimeMillis();
        emitters.put(emitterId, emitter);
        
        emitter.onCompletion(() -> emitters.remove(emitterId));
        emitter.onTimeout(() -> emitters.remove(emitterId));
        emitter.onError((e) -> emitters.remove(emitterId));
        
        Consumer<ExecutionEvent> eventCallback = event -> {
            try {
                emitter.send(SseEmitter.event()
                        .name(event.getEventType())
                        .data(event));
            } catch (IOException e) {
                log.error("发送 SSE 事件失败", e);
                emitters.remove(emitterId);
            }
        };
        
        try {
            executionPool.execute(new org.springframework.security.concurrent.DelegatingSecurityContextRunnable(() -> {
                var previousAttributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
                try (var taskAttributes = new com.ruoyi.paiagent.config.PaiAgentTaskRequestAttributes()) {
                    org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(taskAttributes);
                    try {
                        WorkflowExecutor executor = engineSelector.selectEngine(authorizedWorkflow);
                        executor.executeWithCallback(authorizedWorkflow, inputData, eventCallback);
                        emitter.complete();
                    } catch (Exception e) {
                        log.error("工作流执行失败", e);
                        try {
                            emitter.send(SseEmitter.event()
                                    .name("ERROR")
                                    .data(ExecutionEvent.workflowComplete("FAILED", e.getMessage(), 0)));
                        } catch (IOException ex) {
                            log.error("发送错误事件失败", ex);
                        }
                        emitter.complete();
                    }
                } finally {
                    if (previousAttributes == null) org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
                    else org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(previousAttributes);
                }
            }));
        } catch (java.util.concurrent.RejectedExecutionException rejected) {
            emitters.remove(emitterId);
            emitter.completeWithError(rejected);
            throw new IllegalStateException("工作流执行队列已满，请稍后重试", rejected);
        }

        return emitter;
    }

    private List<ExecutionResponse.NodeResult> parseNodeResults(String nodeResults) {
        if (nodeResults == null || nodeResults.isBlank()) {
            return Collections.emptyList();
        }

        try {
            return JSON.parseArray(nodeResults, ExecutionResponse.NodeResult.class);
        } catch (Exception e) {
            log.warn("解析执行节点结果失败", e);
            return Collections.emptyList();
        }
    }

    private ExecutionSnapshotResponse toSnapshotResponse(ExecutionSnapshot snapshot) {
        ExecutionSnapshotResponse response = new ExecutionSnapshotResponse();
        response.setId(snapshot.getId());
        response.setExecutionId(snapshot.getExecutionId());
        response.setFlowId(snapshot.getFlowId());
        response.setNodeId(snapshot.getNodeId());
        response.setNodeType(snapshot.getNodeType());
        response.setNodeName(snapshot.getNodeName());
        response.setStatus(snapshot.getStatus());
        response.setInputData(parseJsonMap(snapshot.getInputData()));
        response.setOutputData(parseJsonMap(snapshot.getOutputData()));
        response.setErrorMessage(snapshot.getErrorMessage());
        response.setStartedAt(snapshot.getStartedAt());
        response.setCompletedAt(snapshot.getCompletedAt());
        response.setDuration(snapshot.getDuration());
        response.setRetryCount(snapshot.getRetryCount());
        response.setExecutionOrder(snapshot.getExecutionOrder());
        response.setCreatedAt(snapshot.getCreatedAt());
        return response;
    }

    private ExecutionVariableResponse toVariableResponse(ExecutionVariable variable) {
        ExecutionVariableResponse response = new ExecutionVariableResponse();
        response.setId(variable.getId());
        response.setExecutionId(variable.getExecutionId());
        response.setVariableName(variable.getVariableName());
        response.setVariableType(variable.getVariableType());
        response.setVariableValue(variable.getVariableValue());
        response.setIsModified(variable.getIsModified() != null && variable.getIsModified() == 1);
        response.setCreatedAt(variable.getCreatedAt());
        response.setUpdatedAt(variable.getUpdatedAt());
        return response;
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return JSON.parseObject(json);
        } catch (Exception e) {
            log.warn("解析 JSON 对象失败: {}", json, e);
            return Collections.emptyMap();
        }
    }
}
