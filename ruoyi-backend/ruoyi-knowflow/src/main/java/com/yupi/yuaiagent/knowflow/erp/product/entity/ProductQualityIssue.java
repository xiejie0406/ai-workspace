package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_quality_issue")
public class ProductQualityIssue {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long taskId;
    private Long rowId;
    private String issueType;
    private String issueLevel;
    private String fieldName;
    private String issueMessage;
    private String suggestion;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
