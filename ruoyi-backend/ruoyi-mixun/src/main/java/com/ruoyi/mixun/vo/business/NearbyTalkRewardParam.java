package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkRewardParam {

    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long talkId;

//    @ApiModelProperty(value = "对方uid")
//    private Long uid;

    @ApiModelProperty(value = "商品id")
    private Long productId;

    @ApiModelProperty(value = "打赏的密币数")
    private Integer coinAmount;

    @ApiModelProperty(value = "礼物数量")
    private Integer number;

    @ApiModelProperty(value = "经度")
    private Double longitude;

    @ApiModelProperty(value = "纬度")
    private Double latitude;

    @ApiModelProperty(value = "是否匿名打赏 1是 0否，默认不传")
    private Integer anonymity;
}
