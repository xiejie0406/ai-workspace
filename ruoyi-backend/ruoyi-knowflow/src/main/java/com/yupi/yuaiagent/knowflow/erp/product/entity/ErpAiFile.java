package com.yupi.yuaiagent.knowflow.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_ai_file")
public class ErpAiFile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private Long taskId;
    private String originalName;
    private String storagePath;
    private String fileType;
    private Long fileSize;
    private String mimeType;
    private String uploadStatus;
    private String parseStatus;
    private Long createdBy;
    private LocalDateTime createdAt;
}
