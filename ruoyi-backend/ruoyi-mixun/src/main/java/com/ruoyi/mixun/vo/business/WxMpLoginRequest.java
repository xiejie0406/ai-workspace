package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotNull;

@Data
@ApiModel
@NoArgsConstructor
public class WxMpLoginRequest {

    @ApiModelProperty("微信登录授权码")
    @NotNull(message = "授权码为空")
    private String code;
}
