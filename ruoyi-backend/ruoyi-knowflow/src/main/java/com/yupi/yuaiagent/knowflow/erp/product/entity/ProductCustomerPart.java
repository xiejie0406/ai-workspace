package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_customer_part")
public class ProductCustomerPart {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String customerCode;
    private String customerName;
    private String customerPartNo;
    private String customerPartName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
