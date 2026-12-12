package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@ApiModel
@Data
@NoArgsConstructor
public class ChatPositionParam {

    @NotBlank(message = "经度不能为空")
    @ApiModelProperty(value = "经度")
    private String longitude;

    @NotBlank(message = "纬度不能为空")
    @ApiModelProperty(value = "纬度")
    private String latitude;
}
