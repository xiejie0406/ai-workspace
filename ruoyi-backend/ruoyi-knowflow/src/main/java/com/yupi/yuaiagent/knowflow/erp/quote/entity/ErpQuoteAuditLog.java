package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_audit_log")
public class ErpQuoteAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private String action;
    private String beforeText;
    private String afterText;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createdAt;
}
