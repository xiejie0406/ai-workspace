package com.ruoyi.mixun.util.tiktok.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TikTokSessionKeyDTO implements Serializable {

    private static final long serialVersionUID = 7115098074667524246L;
    private Boolean success;
    private String openId;
    private String unionId;
    private String sessionKey;
    private String anonymousOpenId;
    private Integer errNo;
    private String errTips;

}
