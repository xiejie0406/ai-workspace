package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

@ApiModel
@Data
@NoArgsConstructor
@ToString
public class ApiUserInfoDTO implements Serializable {
    private static final long serialVersionUID = -6238467913289078605L;
    @ApiModelProperty("用户UID")
    private Long uid;
    @ApiModelProperty("用户认证状态：0-只产生了uid，1-已设置性别，2-已实名认证")
    private Integer initialized;
    @ApiModelProperty("用户性别: M-男，F-女")
    private String sex;
    @ApiModelProperty("用户昵称")
    private String nickname;
    @ApiModelProperty("用户生日")
    private String birthday;
    @ApiModelProperty("用户设备定位的省份")
    private String rtProv;
    @ApiModelProperty("用户设备定位的城市")
    private String rtCity;
    @ApiModelProperty("用户手机号")
    private String mobile;
    @ApiModelProperty("用户头像")
    private String avatarUrl;
    @ApiModelProperty("认证参考头像")
    private transient String certAvatarUrl;
    @ApiModelProperty("用户签名")
    private String signature;
    @ApiModelProperty("用户是否在线")
    private Boolean online;
//    @ApiModelProperty("用户认证信息状态")
//    private AuthenticationInfoDTO authentications;
    @ApiModelProperty("身份证实名是否通过 0待审核1审核通过2审核不通过")
    private Integer idcardAuth;
    @ApiModelProperty("用户权限信息")
//    private UserPermissionDTO permissions;
    private String rongcloudUid; // 融云用户id，前缀区分不同项目的用户，如mgc_b_2000000001
    private String rongcloudToken;
    @ApiModelProperty("用户相册列表")
    private List<String> albumImageUrls;
    @ApiModelProperty("用户声卡数量")
    private Integer voiceClipCount;
    @ApiModelProperty("用户使用中的声卡")
    private String voiceClipUrl;
    @ApiModelProperty("用户使用中的声卡时长")
    private Integer voiceClipDuration;
    @ApiModelProperty("用户文本消息收费价格")
    private Integer msgUnitPrice;
    @ApiModelProperty("用户语音消息收费价格")
    private Integer voiceChatUnitPrice;
    @ApiModelProperty("用户视频消息收费价格")
    private Integer videoChatUnitPrice;
    @ApiModelProperty("用户是否有充值过")
    private Boolean recharged;
    @ApiModelProperty("用户基本资料信息JSON（年龄、收入、学历、是否已婚、身高）{\"self\":{\"marry\":\"未婚\",\"height\":\"179cm\",\"income\":\"10000\",\"edu\":\"本科\"}}")
    private String extInfo;
    @ApiModelProperty("昵称审核状态：0-待审核，1-审核通过，2-审核不通过")
    private Integer nicknameVerifyStatus;
    @ApiModelProperty("签名审核状态：0-待审核，1-审核通过，2-审核不通过")
    private Integer signatureVerifyStatus;
    @ApiModelProperty("用户头像审核状态：0-待审核，1-审核通过，2-审核不通过")
    private Integer avatarVerifyStatus;
    @ApiModelProperty("用户头像审核结果原因")
    private String avatarVerifyReason;
    @ApiModelProperty("清除过实名信息提示消息")
    private String clearAuthMsg; // 清除过实名信息提示消息
    @ApiModelProperty("婚姻：未婚、已婚")
    private String marry;
    @ApiModelProperty("身高")
    private String height;
    @ApiModelProperty("收入")
    private String income;
    @ApiModelProperty("学历")
    private String edu;
    @ApiModelProperty("工作")
    private String job;
    @ApiModelProperty("家乡")
    private String homeland;
    @ApiModelProperty("是否提现过")
    private Boolean hasWithdraw;
    @ApiModelProperty("受信环境标识：0-正常，1-需要重新认证，2-待审核")
    private Integer te;
    @ApiModelProperty("女用户荣誉等级")
    private Integer honourLevel;
    @ApiModelProperty("美颜权限")
    private Boolean beautyEnabled;
    @ApiModelProperty("对该用户备注名")
    private String remarkName;
    @ApiModelProperty("当前用户是否需要自动撤销注销")
    private Boolean needRevokeCancel;
    @ApiModelProperty("曝光度分")
    private Integer exposeScore;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date regTime;
    @ApiModelProperty("账户分")
    private Integer score;
    @ApiModelProperty("资料(头像和昵称)状态 0待审核1正常2已拒绝")
    private Integer userInfoStatus;
    @ApiModelProperty("是否优质")
    private Boolean isPrior;
    @ApiModelProperty("登录状态：默认0正常，1异常")
    private Integer loginStatus;//登录状态：默认0正常，1异常
    @ApiModelProperty("是否真人")
    private Integer isTrueman;
    @ApiModelProperty("充值次数")
    private Integer rechargeNumTotal;
    @ApiModelProperty("登录状态描述")
    private String loginStatusDesc;
    @ApiModelProperty("女用户是否屏蔽曝光")
    private Integer isExposeShield;
}
