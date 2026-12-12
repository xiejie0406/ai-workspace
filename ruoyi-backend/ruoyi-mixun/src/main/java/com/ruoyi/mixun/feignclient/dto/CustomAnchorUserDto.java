package com.ruoyi.mixun.feignclient.dto;

import java.io.Serializable;

/**
 * 首页推荐用户信息
 */
public class CustomAnchorUserDto implements Serializable {

    /** uid */
    private Long uid;

    /** 昵称 */
    private String nickname;

    /** 视频彩铃URL */
    private String videoRingtoneUrl;

    /** 个性签名 */
    private String signature;

    /** 是否优质 */
    private Boolean prior;


}
