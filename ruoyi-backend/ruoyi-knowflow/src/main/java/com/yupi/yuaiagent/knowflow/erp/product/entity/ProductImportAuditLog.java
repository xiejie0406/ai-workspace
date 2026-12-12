package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_import_audit_log")
public class ProductImportAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long rowId;
    private Long productId;
    private String action;
    private String beforeJson;
    private String afterJson;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createdAt;
}
