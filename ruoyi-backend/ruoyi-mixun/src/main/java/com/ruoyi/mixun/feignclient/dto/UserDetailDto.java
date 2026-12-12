package com.ruoyi.mixun.feignclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 用户详细信息
 */
@Data
@NoArgsConstructor
@ToString
public class UserDetailDto implements Serializable {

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

    /** 个性签名 */
    private String signature;

    /** 相册 */
    private List<String> albumImageUrls;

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

    /** 聊天权限 */
    private Boolean chat;

    /** 声卡URL */
    private String voiceClipUrl;

    /** 声卡时长 */
    private Integer voiceClipDuration;

    /** 视频彩铃URL */
    private String videoRingtoneUrl;

    /** 视频彩铃时长 */
    private Integer videoRingtoneDuration;

    /** 最近活跃时间戳 */
    private Date activeTime;

    /** 是否优质女用户 */
    private Boolean prior;

    /** 备注名 */
    private String remarkName;

    /** 用户扩展信息，json串 */
    private String extInfo;

    /** 消息单价 */
    private Integer msgUnitPrice;

    /** 语音通话单价 */
    private Integer voiceUnitPrice;

    /** 视频通话单价 */
    private Integer videoUnitPrice;

    /** 手机号 */
    private String mobile;

    /** 是否拉黑对方 */
    private Boolean isInBlacklist;

    /**自定义挑选的视频信息**/
    private String videoInfo;

}
