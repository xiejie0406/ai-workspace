package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_esign_callback")
public class ErpQuoteEsignCallback {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long esignRequestId;
    private Long quoteId;
    private String provider;
    private String callbackStatus;
    private String callbackPayload;
    private LocalDateTime createdAt;
}
