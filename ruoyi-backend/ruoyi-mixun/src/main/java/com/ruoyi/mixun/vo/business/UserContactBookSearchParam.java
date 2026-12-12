package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class UserContactBookSearchParam extends PageParamRequest{

    @ApiModelProperty(value = "用户昵称")
    private String nickname;

}
