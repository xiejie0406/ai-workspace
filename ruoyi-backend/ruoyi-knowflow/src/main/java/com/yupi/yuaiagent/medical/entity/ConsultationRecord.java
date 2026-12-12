package com.yupi.yuaiagent.medical.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 医疗咨询记录实体
 * 
 * 对应数据库表: medical_consultations
 * 
 * @author yupi
 */
@Data
public class ConsultationRecord {
    
    /**
     * 记录ID
     */
    private Long id;
    
    /**
     * 医生ID
     */
    private Long doctorId;
    
    /**
     * 患者信息（脱敏）
     */
    private String patientInfo;
    
    /**
     * 咨询问题
     */
    private String question;
    
    /**
     * AI回答
     */
    private String answer;
    
    /**
     * 检索到的文档引用（JSONB）
     */
    private Map<String, Object> retrievedDocs;
    
    /**
     * 回答评分 1-5
     */
    private Integer rating;
    
    /**
     * 反馈意见
     */
    private String feedback;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
