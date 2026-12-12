package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_sales_order")
public class ErpSalesOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String salesOrderNo;
    private Long quoteId;
    private Integer quoteVersion;
    private Long customerId;
    private String customerName;
    private String currency;
    private BigDecimal taxRate;
    private BigDecimal totalAmount;
    private String paymentTerms;
    private String deliveryTerms;
    private String orderStatus;
    private String sourceFileIds;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
