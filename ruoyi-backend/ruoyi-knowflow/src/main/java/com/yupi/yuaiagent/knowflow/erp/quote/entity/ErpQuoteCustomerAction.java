package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_customer_action")
public class ErpQuoteCustomerAction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long quoteId;
    private Long shareLinkId;
    private String actionType;
    private String customerName;
    private String customerEmail;
    private String customerNote;
    private String clientIp;
    private LocalDateTime createdAt;
}
