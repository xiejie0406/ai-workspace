package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;

@ApiModel("apple授权登录")
@Data
public class AppleLoginReply implements Serializable {

    private static final long serialVersionUID = 1L;

    private String user;

    @ApiModelProperty(value = "apple授权登录码", required = true)
    @NotEmpty(message = "apple授权登录码不能为空")
    private String identityToken;

    @ApiModelProperty("广告点击id")
    private String clickId;

    @ApiModelProperty("分享uid")
    private Long shareUid;
}
