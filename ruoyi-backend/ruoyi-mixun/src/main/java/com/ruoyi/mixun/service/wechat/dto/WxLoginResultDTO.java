package com.ruoyi.mixun.service.wechat.dto;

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

    private String sessionKey;
    private String openId;
    private String unionId;
    private String nickname;
    private String avatar;

    private Integer errCode;
    private String errMsg;

}
