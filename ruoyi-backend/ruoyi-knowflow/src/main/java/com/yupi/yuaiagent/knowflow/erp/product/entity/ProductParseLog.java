package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_parse_log")
public class ProductParseLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Long taskId;
    private String parserType;
    private String parserVersion;
    private String modelName;
    private String promptVersion;
    private String status;
    private String errorCode;
    private String errorMessage;
    private String rawExcerpt;
    private Integer extractedRows;
    private Long durationMs;
    private Long operatorId;
    private String operatorName;
    private LocalDateTime createdAt;
}
