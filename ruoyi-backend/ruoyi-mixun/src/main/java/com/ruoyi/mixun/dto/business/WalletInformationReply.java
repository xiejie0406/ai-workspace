package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class WalletInformationReply implements Serializable {
    private static final long serialVersionUID = -6791332954862165477L;
    @ApiModelProperty(value = "我的密宝")
    private BigDecimal secretMoney; // 对应数据库中的 secret_money

    @ApiModelProperty(value = "可提现收益")
    private BigDecimal withdrawableIncome; // 对应数据库中的 secret_money


}
