package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_dedup_decision")
public class ProductDedupDecision {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long rowId;
    private Long candidateId;
    private String decisionType;
    private Long targetProductId;
    private Long targetRowId;
    private String reason;
    private Long operatorId;
    private String operatorName;
    private Boolean supervisorApproved;
    private Long supervisorId;
    private String supervisorName;
    private String supervisorReason;
    private LocalDateTime createdAt;
}
