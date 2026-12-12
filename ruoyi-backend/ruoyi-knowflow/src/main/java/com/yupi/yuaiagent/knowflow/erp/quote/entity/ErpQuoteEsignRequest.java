package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_esign_request")
public class ErpQuoteEsignRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private String provider;
    private String externalRequestNo;
    private String signStatus;
    private String signUrl;
    private String requestPayload;
    private String createdBy;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
