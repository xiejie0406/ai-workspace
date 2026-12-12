package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_ai_eval_case")
public class ProductAiEvalCase {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String caseType;
    private String caseName;
    private String inputJson;
    private String expectedJson;
    private String difficulty;
    private Boolean enabled;
    private LocalDateTime createdAt;
}
