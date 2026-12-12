package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_unit")
public class ProductUnit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String unitCode;
    private String unitName;
    private String unitSymbol;
    private Integer precisionScale;
    private String baseUnit;
    private BigDecimal conversionRate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
