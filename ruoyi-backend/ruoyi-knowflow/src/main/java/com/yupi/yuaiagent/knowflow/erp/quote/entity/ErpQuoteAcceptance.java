package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_acceptance")
public class ErpQuoteAcceptance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Integer quoteVersion;
    private String acceptedBy;
    private String acceptanceChannel;
    private String attachmentPath;
    private String customerNote;
    private String auditSnapshot;
    private LocalDateTime acceptedAt;
    private LocalDateTime createdAt;
}
