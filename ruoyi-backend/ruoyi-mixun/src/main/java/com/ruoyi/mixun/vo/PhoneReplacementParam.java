package com.ruoyi.mixun.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class PhoneReplacementParam implements Serializable {

    private static final long serialVersionUID = -797373497400755175L;
    @ApiModelProperty(value = "原手机号")
    private String mobile;
    @ApiModelProperty(value = "绑定手机号")
    private String targetMobile;
    @NotBlank
    @ApiModelProperty(value = "短信验证码")
    private String smsCode;

}
