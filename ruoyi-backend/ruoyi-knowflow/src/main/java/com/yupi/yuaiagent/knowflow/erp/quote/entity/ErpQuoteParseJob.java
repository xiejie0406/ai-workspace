package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_parse_job")
public class ErpQuoteParseJob {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long sourceDocumentId;
    private Long fileId;
    private String jobType;
    private String jobStatus;
    private String engineType;
    private String engineName;
    private String confidenceSummary;
    private String errorMessage;
    private String createdBy;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
