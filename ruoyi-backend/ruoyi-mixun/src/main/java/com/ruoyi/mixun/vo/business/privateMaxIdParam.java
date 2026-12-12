package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class privateMaxIdParam extends PageParamRequest {

    @ApiModelProperty(value = "最大id")
    private Long id;

    @ApiModelProperty(value = "发送者id")
    private Long fromId;

}
