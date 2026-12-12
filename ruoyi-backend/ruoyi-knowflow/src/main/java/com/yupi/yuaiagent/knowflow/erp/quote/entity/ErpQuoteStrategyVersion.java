package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_strategy_version")
public class ErpQuoteStrategyVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String strategyCode;
    private Integer versionNo;
    private String versionName;
    private String versionStatus;
    private String changeNote;
    private String createdBy;
    private String publishedBy;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
