package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_proforma_invoice")
public class ErpProformaInvoice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String piNo;
    private Long quoteId;
    private Long customerId;
    private String customerName;
    private String currency;
    private BigDecimal totalAmount;
    private String piStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
