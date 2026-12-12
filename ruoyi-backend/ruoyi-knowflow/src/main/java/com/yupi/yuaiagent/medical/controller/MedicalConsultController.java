package com.yupi.yuaiagent.medical.controller;

import com.yupi.yuaiagent.medical.dto.ConsultRequest;
import com.yupi.yuaiagent.medical.dto.ConsultResponse;
import com.yupi.yuaiagent.medical.entity.ConsultationRecord;
import com.yupi.yuaiagent.medical.service.MedicalConsultService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;

/**
 * 医疗咨询控制器
 * 
 * 提供医疗咨询相关的 REST API
 * 
 * @author yupi
 */
@Slf4j
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/medical")
@Tag(name = "医疗咨询接口", description = "基于RAG的医疗辅助决策系统")

public class MedicalConsultController {
    
    @Resource
    private MedicalConsultService consultService;
    
    /**
     * 医疗咨询 - SSE 流式响应（推荐）
     * 
     * 使用 SSE (Server-Sent Events) 实现实时流式输出，提升用户体验
     */
    @Operation(summary = "医疗咨询（流式）", description = "基于诊疗指南提供用药和诊疗建议，支持实时流式输出")
    @GetMapping(value = "/consult/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> consultStream(
            @Parameter(description = "咨询问题", example = "2型糖尿病患者的用药方案推荐", required = true)
            @RequestParam String question,
            
            @Parameter(description = "专科", example = "内分泌科")
            @RequestParam(required = false) String specialty,
            
            @Parameter(description = "患者信息（年龄、病史等）", 
                       example = "65岁男性，糖尿病病史10年，目前HbA1c 8.5%")
            @RequestParam(required = false) String patientInfo,
            
            @Parameter(description = "医生ID", example = "1001")
            @RequestParam(required = false) Long doctorId,
            
            @Parameter(description = "文档类型（多选）", example = "guideline,drug_manual")
            @RequestParam(required = false) String docTypes,
            
            @Parameter(description = "发布年份（最早）", example = "2020")
            @RequestParam(required = false) Integer yearFrom) {
        
        // 构建请求对象
        ConsultRequest request = ConsultRequest.builder()
            .question(question)
            .specialty(specialty)
            .patientInfo(patientInfo)
            .doctorId(com.ruoyi.common.utils.SecurityUtils.getUserId())
            .yearFrom(yearFrom)
            .build();
        
        // 解析文档类型
        if (docTypes != null && !docTypes.isEmpty()) {
            request.setDocTypes(Arrays.asList(docTypes.split(",")));
        } else {
            // 默认检索指南和用药手册
            request.setDocTypes(Arrays.asList("guideline", "drug_manual"));
        }
        
        // 流式响应
        return consultService.consultStream(request)
            .map(chunk -> ServerSentEvent.<String>builder()
                .data(chunk)
                .build());
    }
    
    /**
     * 医疗咨询 - 同步响应（带参考文献）
     */
    @Operation(summary = "医疗咨询（同步）", description = "获取完整回答和参考文献列表")
    @PostMapping("/consult/sync")
    public ConsultResponse consultSync(@RequestBody ConsultRequest request) {
        request.setDoctorId(com.ruoyi.common.utils.SecurityUtils.getUserId());
        // 设置默认文档类型
        if (request.getDocTypes() == null || request.getDocTypes().isEmpty()) {
            request.setDocTypes(Arrays.asList("guideline", "drug_manual"));
        }
        
        return consultService.consult(request);
    }
    
    /**
     * 获取咨询历史
     */
    @Operation(summary = "咨询历史", description = "获取医生的历史咨询记录")
    @GetMapping("/consult/history")
    public List<ConsultationRecord> getHistory(
            @Parameter(description = "医生ID", required = true)
            @RequestParam(required = false) Long doctorId,
            
            @Parameter(description = "返回数量", example = "20")
            @RequestParam(defaultValue = "20") int limit) {
        
        return consultService.getHistory(com.ruoyi.common.utils.SecurityUtils.getUserId(), limit);
    }
    
    /**
     * 评价咨询结果
     */
    @Operation(summary = "评价咨询", description = "对咨询结果进行评分和反馈")
    @PostMapping("/consult/rate")
    public void rateConsultation(
            @Parameter(description = "咨询记录ID", required = true)
            @RequestParam Long consultId,
            
            @Parameter(description = "评分 1-5", required = true)
            @RequestParam Integer rating,
            
            @Parameter(description = "反馈意见")
            @RequestParam(required = false) String feedback) {
        
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("评分必须在 1-5 之间");
        }
        
        consultService.rateConsultation(consultId, rating, feedback);
    }
}
