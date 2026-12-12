package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_audit_log")
public class ErpWarehouseAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String auditNo;
    private String bizType;
    private String bizNo;
    private String action;
    private String beforeStatus;
    private String afterStatus;
    private String operatorId;
    private String operatorName;
    private String remark;
    private String payloadJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
