package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@ApiModel("向Apple校验的所有返回结果")
@Data
public class AppleReply implements Serializable {
    @ApiModelProperty("交易环境：可能的值：Sandbox, Production")
    private String environment;
    @ApiModelProperty("收据信息")
    private AppleReceiptReply receipt;
    @ApiModelProperty("如果收据有效，或者0如果有错误，则返回状态代码。状态码反映了整个应用收据的状态。")
    private String status;
    @ApiModelProperty("苹果支付成功状态码，-1-失败，0-成功")
    private Integer applePaySuccessCode = -1;
    @ApiModelProperty(value = "购买的产品的唯一标识符")
    private String productId;
    @ApiModelProperty(value = "交易的唯一标识符，例如购买、恢复或续订")
    private String transactionId;
    @ApiModelProperty(value = "应用内购买的时间，采用类似于 ISO 8601 的日期时间格式")
    private LocalDateTime purchaseDate;
    @ApiModelProperty(value = "App Store 用于唯一标识所购买的应用程序")
    private String appItemId;
}
