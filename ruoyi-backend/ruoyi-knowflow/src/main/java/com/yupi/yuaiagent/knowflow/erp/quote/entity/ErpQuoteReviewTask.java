package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_review_task")
public class ErpQuoteReviewTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long sourceDocumentId;
    private Long fieldId;
    private String taskType;
    private String taskStatus;
    private String priority;
    private String title;
    private String reason;
    private String assignedRole;
    private String resolvedBy;
    private String resolutionNote;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
