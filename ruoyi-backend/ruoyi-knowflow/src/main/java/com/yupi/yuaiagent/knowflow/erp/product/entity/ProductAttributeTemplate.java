package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_attribute_template")
public class ProductAttributeTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productType;
    private Long categoryId;
    private String attrCode;
    private String attrName;
    private String attrType;
    private String attrUnit;
    private Boolean required;
    private String optionJson;
    private Integer sortOrder;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
