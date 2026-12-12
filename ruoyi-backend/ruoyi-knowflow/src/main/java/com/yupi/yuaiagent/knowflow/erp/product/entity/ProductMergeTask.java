package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_merge_task")
public class ProductMergeTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskName;
    private Long masterProductId;
    private String duplicateProductIdsJson;
    private String mergeStatus;
    private String riskLevel;
    private String impactSummaryJson;
    private String aiReason;
    private Long operatorId;
    private String operatorName;
    private Long approverId;
    private String approverName;
    private LocalDateTime mergedAt;
    private LocalDateTime createdAt;
}
