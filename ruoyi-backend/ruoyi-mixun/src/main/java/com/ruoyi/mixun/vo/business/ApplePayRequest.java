package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Data
public class ApplePayRequest {

    @NotEmpty(message = "userId不能为空")
    @ApiModelProperty("userId")
    private String userId;
    @NotEmpty(message = "交易的唯一标识符不能为空")
    @ApiModelProperty(value = "交易的唯一标识符，例如购买、恢复或续订")
    private String transactionId;
    @NotEmpty(message = "交易环境不能为空")
    @ApiModelProperty("交易环境：可能的值：Sandbox, Production")
    private String receipt;
    @NotNull(message = "支付环境不能为空")
    @ApiModelProperty("是否生产环境 false代表苹果沙箱环境，true代表真实支付环境")
    private Boolean chooseEnv;
    /**
     * 发起支付请求时返回前端的订单号
     */
    @NotEmpty(message = "商户订单号不能为空")
    @ApiModelProperty("商户订单号")
    private String rechargeId;
}
