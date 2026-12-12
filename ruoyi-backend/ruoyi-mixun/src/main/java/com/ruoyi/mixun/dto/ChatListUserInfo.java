package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@ApiModel
@Data
@NoArgsConstructor
public class ChatListUserInfo {
    private String sex;
    private String nickname;
    private String birthday;
    @ApiModelProperty("认证状态")
    private Integer initialized;
    private String avatarUrl;
    private String rtProv;
    private String rtCity;
    private Boolean online;
    private Boolean voice;
    private Boolean video;//视频通话权限
    private Integer ghost;
    private Boolean strangerCall;
    @ApiModelProperty("用户是否是vip")
    private Boolean vip;
    @ApiModelProperty("vip类型：1-普通, 2-超级")
    private Integer vipType;
    @ApiModelProperty("用户是否是开通畅聊")
    private Boolean chatFreelyCard;
}
