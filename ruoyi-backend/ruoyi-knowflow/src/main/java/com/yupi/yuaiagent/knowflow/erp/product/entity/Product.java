package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productCode;
    private String productName;
    private String productType;
    private Long categoryId;
    private String categoryName;
    private String specModel;
    private String unit;
    private String material;
    private String color;
    private String brand;
    private String drawingNo;
    private String version;
    private String customerPartNo;
    private String supplierPartNo;
    private String barcode;
    private BigDecimal purchasePrice;
    private BigDecimal costPrice;
    private BigDecimal salePrice;
    private String currency;
    private BigDecimal taxRate;
    private BigDecimal minOrderQty;
    private BigDecimal safetyStock;
    private Integer leadTimeDays;
    private String status;
    private Long sourceTaskId;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
