package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_attribute_value")
public class ProductAttributeValue {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long templateId;
    private String attrCode;
    private String attrName;
    private String attrValue;
    private String attrUnit;
    private String source;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
