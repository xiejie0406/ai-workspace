package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("erp_quote_match_candidate")
public class ErpQuoteMatchCandidate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private Long productId;
    private String productCode;
    private String productName;
    private String specModel;
    private BigDecimal score;
    private String matchSource;
    private String matchReason;
    private Boolean selected;
    private LocalDateTime createdAt;
}
