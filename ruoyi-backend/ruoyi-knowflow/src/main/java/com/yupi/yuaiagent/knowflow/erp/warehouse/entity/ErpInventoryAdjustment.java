package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_inventory_adjustment")
public class ErpInventoryAdjustment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String adjustmentNo;
    private String adjustmentType;
    private String itemCode;
    private String itemName;
    private String warehouseCode;
    private String locationCode;
    private String lotNo;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private String reason;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
