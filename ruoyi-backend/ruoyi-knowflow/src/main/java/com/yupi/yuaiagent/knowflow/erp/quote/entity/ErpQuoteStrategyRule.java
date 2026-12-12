package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote_strategy_rule")
public class ErpQuoteStrategyRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleCode;
    private String strategyCode;
    private Long versionId;
    private String ruleStatus;
    private String ruleName;
    private String customerLevel;
    private String productType;
    private BigDecimal minQuantity;
    private BigDecimal maxQuantity;
    private BigDecimal marginAdjustment;
    private BigDecimal fixedMargin;
    private Boolean enabled;
    private Integer priority;
    private String description;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
