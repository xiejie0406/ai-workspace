package com.ruoyi.mixun.util.tiktok.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TikTokAccessTokenDTO implements Serializable {

    private static final long serialVersionUID = -1121871154833026417L;
    private String accessToken;
    private Integer expiresTime;
}
