package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_inventory_transaction")
public class ErpInventoryTransaction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transactionNo;
    private String transactionType;
    private String itemCode;
    private String itemName;
    private String warehouseCode;
    private String warehouseName;
    private String locationCode;
    private String lotNo;
    private BigDecimal changeQty;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private String sourceBizType;
    private String sourceBizNo;
    private String remark;
    private LocalDateTime transactionAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
