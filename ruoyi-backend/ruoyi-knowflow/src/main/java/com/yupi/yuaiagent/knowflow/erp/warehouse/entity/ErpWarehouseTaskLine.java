package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_task_line")
public class ErpWarehouseTaskLine {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskNo;
    private String lineNo;
    private String itemCode;
    private String itemName;
    private String warehouseCode;
    private String warehouseName;
    private String locationCode;
    private String lotNo;
    private BigDecimal planQty;
    private BigDecimal actualQty;
    private String lineStatus;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
