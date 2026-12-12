package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class ChatCirclePageParam extends PageParamRequest {

    @ApiModelProperty(value = "圈子名称")
    private String name;

}
