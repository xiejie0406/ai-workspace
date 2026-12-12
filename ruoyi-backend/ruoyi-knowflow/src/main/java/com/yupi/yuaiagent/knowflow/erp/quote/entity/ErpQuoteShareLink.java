package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_share_link")
public class ErpQuoteShareLink {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Integer quoteVersion;
    private String accessToken;
    private String linkStatus;
    private String customerEmail;
    private String createdBy;
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
