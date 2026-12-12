package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("erp_sales_order_line")
public class ErpSalesOrderLine {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long salesOrderId;
    private Long quoteLineId;
    private Integer lineNo;
    private Long productId;
    private String productCode;
    private String productName;
    private String customerPartNo;
    private String specModel;
    private BigDecimal quantity;
    private String unit;
    private LocalDate requiredDeliveryDate;
    private BigDecimal unitPrice;
    private BigDecimal taxRate;
    private BigDecimal lineAmount;
    private String remark;
    private LocalDateTime createdAt;
}
