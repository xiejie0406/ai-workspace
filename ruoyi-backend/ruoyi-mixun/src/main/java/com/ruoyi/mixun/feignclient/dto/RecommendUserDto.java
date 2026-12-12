package com.ruoyi.mixun.feignclient.dto;

import java.io.Serializable;

/**
 * 首页推荐用户信息
 */
public class RecommendUserDto implements Serializable {

    /** uid */
    private Long uid;

    /** 昵称 */
    private String nickname;

    /** 性别 */
    private String sex;

    /** 生日 */
    private String birthday;

    /** 头像 */
    private String avatarUrl;

    /** 省份 */
    private String prov;

    /** 城市 */
    private String city;

    /** 信息状态 */
    private Integer initialized;

    /** 在线状态 */
    private Boolean online;

    /** 语音聊天 */
    private Boolean voice;

    /** 视频聊天 */
    private Boolean video;

    /** 是否优质女用户 */
    private Boolean prior;

    /** 备注名 */
    private String remarkName;

    /** 用户扩展信息，json串 */
    private String extInfo;

    /** 个性签名 */
    private String signature;


}
