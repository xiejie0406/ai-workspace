package com.ruoyi.mixun.service.wechat.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class WxAccessTokenDTO implements Serializable {

    private static final long serialVersionUID = 2289365167797269991L;
    private Boolean success;
    private String accessToken;
    private Integer errCode;
    private String errMsg;

}
