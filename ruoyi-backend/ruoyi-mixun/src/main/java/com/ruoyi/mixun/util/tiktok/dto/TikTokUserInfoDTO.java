package com.ruoyi.mixun.util.tiktok.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TikTokUserInfoDTO implements Serializable {

    private static final long serialVersionUID = 2289365167797269991L;
    private Boolean success;
    private String openId;
    private String unionId;
    private String nickname;
    private String avatar;
    private String sex;

    private Integer errNo;
    private String errTips;

}
