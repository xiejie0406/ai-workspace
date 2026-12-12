package com.ruoyi.mixun.util.weixin;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class WxLoginResultDTO implements Serializable {

    private static final long serialVersionUID = 2289365167797269991L;
    private Boolean success;

    private String accessToken;
    private Integer expiresIn;
    private String refreshToken;
    private String scope;
    private String openId;
    private String unionId;

    private Integer errCode;
    private String errMsg;

}
