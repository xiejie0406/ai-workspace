package com.yupi.yuaiagent.medical.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * 医学文档实体
 * 
 * 对应数据库表: medical_documents
 * 
 * @author yupi
 */
@Data
public class MedicalDocument {
    
    /**
     * 文档唯一标识
     */
    private UUID id;
    
    /**
     * 文档内容
     */
    private String content;
    
    /**
     * 完整元数据（JSONB）
     */
    private Map<String, Object> metadata;
    
    /**
     * 文档类型
     * guideline: 诊疗指南
     * drug_manual: 用药手册
     * case_study: 病例研究
     */
    private String docType;
    
    /**
     * 专科
     * 例如: 内分泌科, 心内科, 神经内科
     */
    private String specialty;
    
    /**
     * 疾病名称
     * 例如: 2型糖尿病, 高血压
     */
    private String disease;
    
    /**
     * 发布年份
     */
    private Integer year;
    
    /**
     * 权威机构
     * 例如: 中华医学会, WHO
     */
    private String authority;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
