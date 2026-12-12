package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote_extracted_field")
public class ErpQuoteExtractedField {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private Long sourceDocumentId;
    private Long parseJobId;
    private String fieldName;
    private String fieldLabel;
    private String fieldValue;
    private String originalValue;
    private String sourcePage;
    private String sourceSnippet;
    private BigDecimal confidence;
    private String reviewStatus;
    private String reviewedBy;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
