package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_source_document")
public class ErpQuoteSourceDocument {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long fileId;
    private String sourceType;
    private String originalName;
    private String storagePath;
    private String parseStatus;
    private String parserName;
    private String extractedText;
    private String parseError;
    private Boolean ocrRequired;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
