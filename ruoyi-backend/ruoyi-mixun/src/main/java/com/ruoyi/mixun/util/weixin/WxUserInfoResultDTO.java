package com.ruoyi.mixun.util.weixin;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@NoArgsConstructor
@ToString
public class WxUserInfoResultDTO implements Serializable {

    private static final long serialVersionUID = -8834683483482660189L;
    private Boolean success;

    private String openId;
    private String nickname;
    private Integer sex;
    private String province;
    private String city;
    private String country;
    private String headImgUrl;
    private String unionId;

    private Integer errCode;
    private String errMsg;

}
