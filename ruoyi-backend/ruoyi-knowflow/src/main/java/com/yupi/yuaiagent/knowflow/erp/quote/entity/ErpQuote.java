package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote")
public class ErpQuote {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String quoteNo;
    private String quoteTitle;
    private Long customerId;
    private String customerName;
    private Long contactId;
    private String currency;
    private BigDecimal taxRate;
    private Boolean taxIncluded;
    private String paymentTerms;
    private String deliveryTerms;
    private LocalDate validUntil;
    private String quoteStatus;
    private String currentStep;
    private String pricingStrategy;
    private BigDecimal targetMargin;
    private BigDecimal totalAmount;
    private BigDecimal totalCost;
    private BigDecimal avgMarginRate;
    private String riskLevel;
    private String riskSummary;
    private String sourceType;
    private String sourceRef;
    private Integer quoteVersion;
    private Long parentQuoteId;
    private Boolean versionLocked;
    private String acceptedBy;
    private Long createdBy;
    private Long approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime sentAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
