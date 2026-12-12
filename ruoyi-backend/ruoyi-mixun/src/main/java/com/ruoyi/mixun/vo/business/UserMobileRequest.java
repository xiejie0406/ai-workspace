package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @Author:
 * @Description:
 * @Date: 2022/8/20 14:48
 */

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class UserMobileRequest {

    @ApiModelProperty("uid")
    @NotNull(message = "uid为空")
    private Long uid;

    @ApiModelProperty("微信登录授权码")
    @NotBlank(message = "授权码为空")
    private String code;
}
