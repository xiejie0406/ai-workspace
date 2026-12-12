package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote_price_snapshot")
public class ErpQuotePriceSnapshot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private Long strategyVersionId;
    private Long strategyRuleId;
    private String strategyCode;
    private String costSource;
    private BigDecimal costPrice;
    private BigDecimal unitPrice;
    private BigDecimal marginRate;
    private BigDecimal lineAmount;
    private String priceExplanation;
    private String riskLevel;
    private String snapshotType;
    private LocalDateTime createdAt;
}
