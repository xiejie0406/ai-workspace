package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_import_row")
public class ProductImportRow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Integer rowIndex;
    private String importAction;
    private String rowStatus;
    private Long matchedProductId;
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
    private String sourceRawJson;
    private String normalizedJson;
    private String aiNormalizedJson;
    private String aiDedupStatus;
    private Long aiDedupTargetId;
    private BigDecimal aiDedupScore;
    private String aiDedupReason;
    private String errorSummary;
    private Long importedProductId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
