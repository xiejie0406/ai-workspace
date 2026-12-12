package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_price_calc_log")
public class ErpQuotePriceCalcLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private String strategyCode;
    private String inputSummary;
    private String outputSummary;
    private String riskLevel;
    private LocalDateTime createdAt;
}
