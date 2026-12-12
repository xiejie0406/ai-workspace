package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_ai_feedback_sample")
public class ProductAiFeedbackSample {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String sampleType;
    private String sourceType;
    private Long sourceId;
    private String inputJson;
    private String aiOutputJson;
    private String humanDecisionJson;
    private String expectedOutputJson;
    private Boolean isGolden;
    private String modelVersion;
    private String promptVersion;
    private LocalDateTime createdAt;
}
