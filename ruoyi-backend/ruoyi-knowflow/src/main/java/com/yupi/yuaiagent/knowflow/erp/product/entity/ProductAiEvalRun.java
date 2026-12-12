package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_ai_eval_run")
public class ProductAiEvalRun {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String runNo;
    private String modelName;
    private String promptVersion;
    private String caseType;
    private Integer totalCount;
    private Integer passedCount;
    private Integer failedCount;
    private BigDecimal score;
    private String status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
