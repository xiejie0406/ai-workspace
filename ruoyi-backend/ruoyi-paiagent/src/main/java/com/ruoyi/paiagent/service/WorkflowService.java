package com.ruoyi.paiagent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.paiagent.dto.WorkflowRequest;
import com.ruoyi.paiagent.dto.WorkflowResponse;
import com.ruoyi.paiagent.entity.Workflow;
import com.ruoyi.paiagent.mapper.WorkflowMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 工作流服务
 */
@Service("paiagentWorkflowService")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class WorkflowService extends ServiceImpl<WorkflowMapper, Workflow> {
    
    /**
     * 创建工作流
     */
    public WorkflowResponse createWorkflow(WorkflowRequest request) {
        rejectInlineSecrets(request.getFlowData());
        Workflow workflow = new Workflow();
        workflow.setName(request.getName());
        workflow.setDescription(request.getDescription());
        rejectInlineSecrets(request.getFlowData());
        workflow.setFlowData(request.getFlowData());
        workflow.setEngineType(request.getEngineType());
        
        workflow.setOwnerId(com.ruoyi.common.utils.SecurityUtils.getUserId());
        this.save(workflow);
        
        return toResponse(workflow);
    }
    
    /**
     * 更新工作流
     */
    public WorkflowResponse updateWorkflow(Long id, WorkflowRequest request) {
        Workflow workflow = this.getById(id);
        if (workflow == null) {
            throw new RuntimeException("工作流不存在");
        }
        
        workflow.setName(request.getName());
        workflow.setDescription(request.getDescription());
        rejectInlineSecrets(request.getFlowData());
        workflow.setFlowData(request.getFlowData());
        workflow.setEngineType(request.getEngineType());
        
        this.updateById(workflow);
        
        return toResponse(workflow);
    }
    
    /**
     * 删除工作流
     */
    public void deleteWorkflow(Long id) {
        if (getById(id) == null) throw new IllegalArgumentException("工作流不存在");
        this.removeById(id);
    }
    
    /**
     * 获取工作流详情
     */
    public WorkflowResponse getWorkflowById(Long id) {
        Workflow workflow = this.getById(id);
        if (workflow == null) {
            throw new RuntimeException("工作流不存在");
        }
        return toResponse(workflow);
    }
    
    /**
     * 查询工作流列表
     */
    public List<WorkflowResponse> listWorkflows() {
        LambdaQueryWrapper<Workflow> wrapper = new LambdaQueryWrapper<>();
        if (!com.ruoyi.common.utils.SecurityUtils.isAdmin(com.ruoyi.common.utils.SecurityUtils.getUserId()))
            wrapper.eq(Workflow::getOwnerId, com.ruoyi.common.utils.SecurityUtils.getUserId());
        wrapper.orderByDesc(Workflow::getUpdatedAt);
        
        List<Workflow> workflows = this.list(wrapper);
        return workflows.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
    
    /**
     * 转换为响应 DTO
     */
    @Override
    public Workflow getById(java.io.Serializable id) {
        Workflow workflow = super.getById(id);
        Long userId = com.ruoyi.common.utils.SecurityUtils.getUserId();
        if (workflow != null && !com.ruoyi.common.utils.SecurityUtils.isAdmin(userId)
            && !userId.equals(workflow.getOwnerId())) return null;
        return workflow;
    }

    private void rejectInlineSecrets(String data) {
        checkJson(com.alibaba.fastjson2.JSON.parse(data));
    }
    private void checkJson(Object value) {
        if (value instanceof java.util.Map<?,?> map) {
            for (var entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey()).toLowerCase(java.util.Locale.ROOT);
                if (java.util.Set.of("apikey", "api_key", "secretkey", "password", "accesstoken").contains(key)
                    && entry.getValue() != null && !String.valueOf(entry.getValue()).isBlank())
                    throw new IllegalArgumentException("流程不得保存密钥，请选择服务端模型配置");
                checkJson(entry.getValue());
            }
        } else if (value instanceof java.util.List<?> list) for (Object item : list) checkJson(item);
    }

    private WorkflowResponse toResponse(Workflow workflow) {
        WorkflowResponse response = new WorkflowResponse();
        BeanUtils.copyProperties(workflow, response);
        return response;
    }
}
