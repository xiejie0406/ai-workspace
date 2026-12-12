package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@ToString
public class WithdrawParam implements Serializable {

    @ApiModelProperty(value = "提现金额（分）",required = true)
    private BigDecimal withdrawRmb;

    @ApiModelProperty(value = "提现渠道 1支付宝 2微信 ")
    private Integer withdrawChannel;

    @ApiModelProperty(value = "可提现提现")
    private BigDecimal withdrawableIncome;

    @ApiModelProperty(value = "账号")
    private String account;
}
