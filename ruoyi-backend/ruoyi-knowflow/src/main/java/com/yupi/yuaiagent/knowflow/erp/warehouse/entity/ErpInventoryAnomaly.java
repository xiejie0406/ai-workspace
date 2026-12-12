package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_inventory_anomaly")
public class ErpInventoryAnomaly {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String anomalyNo;
    @TableField("anomaly_type")
    private String type;
    private String title;
    private String severity;
    private String itemCode;
    private String itemName;
    private String warehouseName;
    private String locationCode;
    private String impact;
    private String explanation;
    private String suggestedAction;
    private String status;
    private String sourceJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
