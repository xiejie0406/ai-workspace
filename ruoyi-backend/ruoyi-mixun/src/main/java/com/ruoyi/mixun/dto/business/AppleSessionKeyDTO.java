package com.ruoyi.mixun.dto.business;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class AppleSessionKeyDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private Boolean success;
    private String openId;
    private String unionId;
    private String sessionKey;
    private String anonymousOpenId;
    private Integer errNo;
    private String errTips;

    private String userId;
    private String email;
    private String fullName;
}
