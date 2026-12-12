package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@ApiModel
@Data
@NoArgsConstructor
public class ChatPositionAreaCodeParam {

    @NotBlank(message = "区域数不能为空")
    @ApiModelProperty(value = "区域数")
    private Integer areaCode;

}
