package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_customer_contact")
public class ErpCustomerContact {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long customerId;
    private String contactName;
    private String phone;
    private String email;
    private String positionName;
    private Boolean primaryContact;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
