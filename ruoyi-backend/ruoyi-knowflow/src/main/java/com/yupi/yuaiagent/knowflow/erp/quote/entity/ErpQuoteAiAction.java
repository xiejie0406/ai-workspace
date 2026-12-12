package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_ai_action")
public class ErpQuoteAiAction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private String actionType;
    private String actionTitle;
    private String actionPayload;
    private String actionStatus;
    private Boolean needsConfirm;
    private String operatorName;
    private LocalDateTime createdAt;
    private LocalDateTime executedAt;
}
