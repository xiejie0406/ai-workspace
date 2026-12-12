package com.ruoyi.mixun.vo.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * @Author:
 * @Description:
 * @Date: 2022/8/20 14:48
 */

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class EnrollRequest {
    @ApiModelProperty(value = "需关注的公众号appId")
    private String mpAppid;

    @Data
    @ToString
    @ApiModel
    @NoArgsConstructor
    public static class UserInfoRequest implements Serializable {

        private static final long serialVersionUID = -6638061688111713253L;


        @NotNull(message = "uid为空")
        @ApiModelProperty("uid")
        private Long uid;
    }

    @Data
    @ToString
    @ApiModel
    @NoArgsConstructor
    public static class WxLoginRequest implements Serializable {

        private static final long serialVersionUID = -6638061688111713253L;
        @ApiModelProperty("微信登录授权码")
//        @NotNull(message = "授权码为空")
        private String code;
        @ApiModelProperty("分享uid")
        private Long shareUid;
//        @NotBlank(message = "encryptedData不能为空")
        private String encryptedData;
//        @NotBlank(message = "iv不能为空")
        private String iv;

        private String rawData;

        private String signature;
    }
}
