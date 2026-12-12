package com.ruoyi.medical.legacy.medical.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.medical.legacy.model.base.BaseEntity;

/**
 * <p>
 * 
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
@TableName("medical_expense")
public class MedicalExpense extends BaseEntity{


//    @TableId(type = IdType.AUTO)


    private String type;

    private Double amount;

    private Long opatientId;
    private String paymentStatus;


    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public Long getOpatientId() {
        return opatientId;
    }

    public void setOpatientId(Long opatientId) {
        this.opatientId = opatientId;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    @Override
    public String toString() {
        return "MedicalExpense{" +
                "type='" + type + '\'' +
                ", amount=" + amount +
                ", opatientId=" + opatientId +
                ", paymentStatus='" + paymentStatus + '\'' +
                '}';
    }
}
