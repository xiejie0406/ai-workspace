package com.ruoyi.mixun.feignclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

/**
 * 用户基础信息
 */
@Data
@NoArgsConstructor
@ToString
public class UserBasicBatchDto implements Serializable {

    private Long uid;

    /** 昵称 */
    private String nickname;

    /** 性别 */
    private String sex;

    /** 生日 */
    private String birthday;

    /** 头像 */
    private String avatarUrl;

    /** 个性签名 */
    private String signature;

    /** 省份 */
    private String prov;

    /** 城市 */
    private String city;

}
