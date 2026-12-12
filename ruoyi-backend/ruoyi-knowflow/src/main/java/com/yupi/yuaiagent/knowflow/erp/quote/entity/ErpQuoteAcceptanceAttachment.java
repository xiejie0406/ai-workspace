package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_acceptance_attachment")
public class ErpQuoteAcceptanceAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long acceptanceId;
    private String originalName;
    private String storagePath;
    private Long fileSize;
    private String fileType;
    private String uploadedBy;
    private LocalDateTime createdAt;
}
