package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_attachment")
public class ProductAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long taskId;
    private Long fileId;
    private String attachmentType;
    private String originalName;
    private String storagePath;
    private String mimeType;
    private Long fileSize;
    private String source;
    private LocalDateTime createdAt;
    private Boolean deleted;
}
