package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_import_mapping")
public class ProductImportMapping {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private String sourceSheet;
    private String sourceColumn;
    private Integer sourceColumnIndex;
    private String targetField;
    private String targetFieldName;
    private BigDecimal confidence;
    private String mappingStatus;
    private String transformRule;
    private String sampleValue;
    private BigDecimal aiConfidence;
    private String aiReason;
    private String aiAlternativesJson;
    private LocalDateTime aiGeneratedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
