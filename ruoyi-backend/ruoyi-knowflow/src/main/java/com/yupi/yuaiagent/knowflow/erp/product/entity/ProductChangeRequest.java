package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_change_request")
public class ProductChangeRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String requestType;
    private String requestStatus;
    private String riskLevel;
    private String beforeJson;
    private String afterJson;
    private String changedFieldsJson;
    private String aiImpactSummary;
    private Long submitterId;
    private String submitterName;
    private Long approverId;
    private String approverName;
    private LocalDateTime approvedAt;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
