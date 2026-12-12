package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_inventory_balance")
public class ErpInventoryBalance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String itemCode;
    private String itemName;
    private String spec;
    private String category;
    private String warehouseCode;
    private String warehouseName;
    private String locationCode;
    private String lotNo;
    @TableField("inventory_status")
    private String status;
    private BigDecimal onHandQty;
    private BigDecimal availableQty;
    private BigDecimal reservedQty;
    private BigDecimal frozenQty;
    private Integer shelfLifeDays;
    private Integer stockAgeDays;
    private LocalDateTime lastTransactionAt;
    private BigDecimal unitCost;
    private String sourceDocument;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
