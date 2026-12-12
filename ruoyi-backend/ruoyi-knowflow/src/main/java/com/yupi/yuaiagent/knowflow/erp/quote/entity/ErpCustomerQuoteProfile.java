package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_customer_quote_profile")
public class ErpCustomerQuoteProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long customerId;
    private String defaultCurrency;
    private BigDecimal defaultTaxRate;
    private String defaultPaymentTerms;
    private String defaultDeliveryTerms;
    private Integer defaultValidDays;
    private BigDecimal defaultTargetMargin;
    private String priceLevel;
    private String riskNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
