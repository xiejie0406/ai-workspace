package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

@ApiModel
@Data
@NoArgsConstructor
@ToString

public class TikTokLoginRequest implements Serializable {

    private static final long serialVersionUID = -6638061688111713253L;
    //登录凭证 code，anonymous_code 只能使用一次，非匿名需要 code，非匿名下的 anonymous_code 用于数据同步，匿名需要 anonymous_code
    @NotNull(message = "登录凭证为空")
    private String code;
//    private String anonymousCode;
    @ApiModelProperty("广告点击id")
    private String clickId;
    @ApiModelProperty("分享uid")
    private Long shareUid;

}
