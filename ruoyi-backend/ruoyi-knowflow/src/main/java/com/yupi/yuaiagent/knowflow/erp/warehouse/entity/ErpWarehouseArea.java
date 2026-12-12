package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_area")
public class ErpWarehouseArea {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String areaCode;
    private String areaName;
    private String warehouseCode;
    private String warehouseName;
    private String areaType;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
