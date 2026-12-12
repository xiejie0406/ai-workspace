package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_import_error")
public class ProductImportError {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long rowId;
    private String fieldName;
    private String errorType;
    private String errorLevel;
    private String errorMessage;
    private String suggestion;
    private Boolean resolved;
    private String fixActionType;
    private String fixActionPayloadJson;
    private String fixExplanation;
    private Boolean autoFixable;
    private LocalDateTime createdAt;
}
