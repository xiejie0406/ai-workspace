package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_parser_job")
public class ProductParserJob {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Long taskId;
    private String parserType;
    private String parserVersion;
    private String jobStatus;
    private String sourceHash;
    private Integer extractedCount;
    private Integer warningCount;
    private Integer errorCount;
    private BigDecimal confidenceAvg;
    private String failureCode;
    private String failureMessage;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
}
