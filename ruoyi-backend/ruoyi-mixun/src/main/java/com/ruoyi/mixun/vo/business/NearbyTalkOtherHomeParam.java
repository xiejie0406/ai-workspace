package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkOtherHomeParam extends PageParamRequest{

    @ApiModelProperty(value = "对方uid")
    private Long uid;

    @ApiModelProperty(value = "1原创，2转发")
    private Integer type;

}
