package com.ruoyi.mixun.service.wechat.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class WxUserInfoDTO implements Serializable {

    private static final long serialVersionUID = 2289365167797269991L;
    private Boolean success;
    private String openId;
    private String unionId;
    private String sessionKey;


    private String nickname;
    private Integer gender;
    private String language;
    private String province;
    private String city;
    private String country;
    private String avatarUrl;
    private String phoneNumber;

    private Integer errCode;
    private String errMsg;

}
