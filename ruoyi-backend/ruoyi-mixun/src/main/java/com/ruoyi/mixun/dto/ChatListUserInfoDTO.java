package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;

@Data
@NoArgsConstructor
@ToString
public class ChatListUserInfoDTO implements Serializable {
    private static final long serialVersionUID = -6712346827530356247L;
    private Long uid;
    private String nickname;
    private String sex;
    private String avatarUrl;
    private String rtProv;
    private String rtCity;
    private Boolean online;//是否在线
    private Boolean voice;//语音通话权限
    private Boolean video;//视频通话权限
    private Integer intimacy;

    private Boolean myFollow;
    private Boolean followMe;
    private Boolean canSendFriendRequest;
    private Boolean isPunish;//是否被处罚禁止登录
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date punishEndTime;//处罚到期时间
    private Integer msgUnitPrice;
    private Integer voiceChatUnitPrice;
    private Integer videoChatUnitPrice;
    //是否后台设置的优质
    private Boolean isPrior;


    // 发送方的语音消息是否需要送审
    private Boolean vma;
    // 鬼服标识
    private Integer gf;
    // 是否在对方的黑名单列表内
    @ApiModelProperty("是否在对方的黑名单列表内")
    private Boolean isInBlacklist;

    private String remarkName;

    @ApiModelProperty("用户扩展信息-json字符串")
    private String extInfo;

    @ApiModelProperty("融云用户id")
    private String rongcloudUid; // 融云用户id，前缀区分不同项目的用户，如mgc_b_2000000001

    @ApiModelProperty("礼物墙亲密等级")
    private Integer intimacyLevel;

    //爱心等级
    private Integer loveLevel;
    //升级需要的钻石
    private Integer nextLevelDiamond;
    //当前等级的钻石数
    private Integer curDiamond;

    public static ChatListUserInfoDTO convertFor(ChatListUserInfo chatListUserInfo) {
        ChatListUserInfoDTO chatListUserInfoDTO = new ChatListUserInfoDTO();

        BeanUtils.copyProperties(chatListUserInfo, chatListUserInfoDTO);
        chatListUserInfoDTO.setGf(chatListUserInfo.getGhost());

        return chatListUserInfoDTO;
    }
}
