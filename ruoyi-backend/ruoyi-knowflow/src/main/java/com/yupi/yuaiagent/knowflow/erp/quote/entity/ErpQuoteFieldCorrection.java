package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_field_correction")
public class ErpQuoteFieldCorrection {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long lineId;
    private Long fieldId;
    private String fieldName;
    private String beforeValue;
    private String afterValue;
    private String correctionReason;
    private String correctedBy;
    private LocalDateTime createdAt;
}
