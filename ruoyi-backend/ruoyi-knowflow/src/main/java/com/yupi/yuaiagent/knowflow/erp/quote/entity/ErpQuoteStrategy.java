package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_strategy")
public class ErpQuoteStrategy {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String strategyCode;
    private String strategyName;
    private String strategyType;
    private Boolean enabled;
    private Integer priority;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
