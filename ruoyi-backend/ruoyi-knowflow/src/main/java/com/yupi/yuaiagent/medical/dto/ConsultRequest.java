package com.yupi.yuaiagent.medical.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 医疗咨询请求 DTO
 * 
 * @author yupi
 */
@Data
@Builder
@Schema(description = "医疗咨询请求")
public class ConsultRequest {
    
    @Schema(description = "咨询问题", example = "2型糖尿病患者的用药方案推荐")
    private String question;
    
    @Schema(description = "专科", example = "内分泌科")
    private String specialty;
    
    @Schema(description = "患者信息", example = "65岁男性，糖尿病病史10年，目前HbA1c 8.5%")
    private String patientInfo;
    
    @Schema(description = "医生ID")
    private Long doctorId;
    
    @Schema(description = "文档类型过滤", example = "[\"guideline\", \"drug_manual\"]")
    private List<String> docTypes;
    
    @Schema(description = "发布年份过滤（最早年份）", example = "2020")
    private Integer yearFrom;
}
