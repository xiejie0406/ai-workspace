package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_import_task")
public class ProductImportTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private String taskNo;
    private String taskName;
    private String currentStep;
    private String status;
    private Integer totalRows;
    private Integer validRows;
    private Integer warningRows;
    private Integer errorRows;
    private Integer newCount;
    private Integer updateCount;
    private Integer skipCount;
    private Integer importedCount;
    private Integer failedCount;
    private String errorMessage;
    private Long createdBy;
    private Long confirmedBy;
    private LocalDateTime confirmedAt;
    private Long importedBy;
    private LocalDateTime importedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
