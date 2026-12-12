package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_ai_action")
public class ProductAiAction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private String actionId;
    private String intent;
    private String payloadJson;
    private String status;
    private BigDecimal confidence;
    private String aiReason;
    private String beforeJson;
    private String afterJson;
    private LocalDateTime createdAt;
    private LocalDateTime executedAt;
    private Long executedBy;
    private LocalDateTime cancelledAt;
    private LocalDateTime revertedAt;
    private Long revertedBy;
    private String revertedSnapshotJson;
}
