package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_file")
public class ErpQuoteFile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private String originalName;
    private String storagePath;
    private String fileType;
    private Long fileSize;
    private String filePurpose;
    private String parseStatus;
    private LocalDateTime createdAt;
}
