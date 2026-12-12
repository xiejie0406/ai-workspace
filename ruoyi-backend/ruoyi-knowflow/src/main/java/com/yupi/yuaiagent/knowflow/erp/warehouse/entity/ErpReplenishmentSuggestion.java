package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_replenishment_suggestion")
public class ErpReplenishmentSuggestion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String suggestionNo;
    private String itemCode;
    private String itemName;
    private String warehouseName;
    private BigDecimal availableQty;
    private BigDecimal safetyStock;
    private BigDecimal suggestedQty;
    private String reason;
    private String priority;
    private String action;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
