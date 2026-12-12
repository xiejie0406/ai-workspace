package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote_line")
public class ErpQuoteLine {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Integer lineNo;
    private String customerItemDesc;
    private String customerPartNo;
    private Long productId;
    private String productCode;
    private String productName;
    private String specModel;
    private BigDecimal quantity;
    private String unit;
    private LocalDate requiredDeliveryDate;
    private BigDecimal costPrice;
    private String costSource;
    private BigDecimal unitPrice;
    private BigDecimal discountRate;
    private BigDecimal marginRate;
    private BigDecimal lineAmount;
    private String matchStatus;
    private BigDecimal matchConfidence;
    private String pricingStrategy;
    private Long strategyVersionId;
    private Long strategyRuleId;
    private Long priceSnapshotId;
    private String pricingExplanation;
    private String lineStatus;
    private String riskFlags;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
