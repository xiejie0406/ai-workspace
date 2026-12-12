package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class FollowParam extends PageParamRequest{

    @ApiModelProperty(value = "用户名称")
    private String name;

    @ApiModelProperty(value = "用户id")
    private Long uid;


}
