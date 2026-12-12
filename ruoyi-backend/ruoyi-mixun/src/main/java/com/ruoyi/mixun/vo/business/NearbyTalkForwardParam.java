package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class NearbyTalkForwardParam {

    @NotNull(message = "说说id不能为空")
    @ApiModelProperty(value = "说说id")
    private Long id;

    @ApiModelProperty(value = "转发内容")
    private String content;

//    private String name;

    @ApiModelProperty(value = "经度")
    private Double longitude;

    @ApiModelProperty(value = "纬度")
    private Double latitude;

}
