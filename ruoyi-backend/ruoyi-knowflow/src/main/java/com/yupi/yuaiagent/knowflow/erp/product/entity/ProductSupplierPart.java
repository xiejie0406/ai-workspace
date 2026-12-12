package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_supplier_part")
public class ProductSupplierPart {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String supplierCode;
    private String supplierName;
    private String supplierPartNo;
    private String supplierPartName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
