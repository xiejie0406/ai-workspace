package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_dedup_candidate")
public class ProductDedupCandidate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long rowId;
    private String candidateType;
    private Long candidateProductId;
    private Long candidateRowId;
    private String candidateProductCode;
    private String candidateProductName;
    private BigDecimal totalScore;
    private BigDecimal ruleScore;
    private BigDecimal vectorScore;
    private BigDecimal rerankScore;
    private String matchedFieldsJson;
    private String rowSnapshotJson;
    private String candidateSnapshotJson;
    private String aiReason;
    private String recommendation;
    private String riskLevel;
    private String decisionStatus;
    private Long decidedBy;
    private String decidedByName;
    private String decisionReason;
    private LocalDateTime decidedAt;
    private LocalDateTime createdAt;
}
