package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@ApiModel
@Data
@NoArgsConstructor
public class IsFollowParam{

    @NotNull
    @ApiModelProperty(value = "关注的用户")
    private Long followUserId;


    @ApiModelProperty(value = "是否关注(关注 true、取关false)")
    private Boolean isFollow;

}
