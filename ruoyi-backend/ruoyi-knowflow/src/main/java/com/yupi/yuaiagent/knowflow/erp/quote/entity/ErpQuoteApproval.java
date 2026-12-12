package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_approval")
public class ErpQuoteApproval {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private String approvalType;
    private String approvalStatus;
    private String reason;
    private Long approverId;
    private String approverName;
    private LocalDateTime approvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
