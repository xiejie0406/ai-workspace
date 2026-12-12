package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_version")
public class ProductVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Integer versionNo;
    private Long changeRequestId;
    private String snapshotJson;
    private String changedFieldsJson;
    private Long publishedBy;
    private String publishedByName;
    private LocalDateTime publishedAt;
}
