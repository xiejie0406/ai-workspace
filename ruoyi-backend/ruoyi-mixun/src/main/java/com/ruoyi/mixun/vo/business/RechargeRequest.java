package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class RechargeRequest implements Serializable {

    @ApiModelProperty(value = "充值商品ID",required = true)
    @NotBlank(message = "充值商品ID不能为空")
    private String rechargeProductId;

    @ApiModelProperty("充值渠道 1支付宝 2微信 3抖音支付 6苹果支付")
    private Integer rechargeChannel;

    @ApiModelProperty("充值终端 1h5 2pc 3公众号 4app")
    private Integer rechargeOsType;

    @ApiModelProperty(value = "充值页面来源",required = true)
    private String paySource;

    @ApiModelProperty(value = "uid")
    private Long uid;

    @ApiModelProperty(value = "启动来源")
    private String startSource;

}
