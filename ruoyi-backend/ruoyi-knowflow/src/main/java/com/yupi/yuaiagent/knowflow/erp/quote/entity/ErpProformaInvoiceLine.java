package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_proforma_invoice_line")
public class ErpProformaInvoiceLine {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long piId;
    private Long quoteLineId;
    private Integer lineNo;
    private String productCode;
    private String productName;
    private BigDecimal quantity;
    private String unit;
    private BigDecimal unitPrice;
    private BigDecimal lineAmount;
    private LocalDateTime createdAt;
}
