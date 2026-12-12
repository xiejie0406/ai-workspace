package com.ruoyi.mixun.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;

@Data
@NoArgsConstructor
@ToString
public class UserInfoChatDTO implements Serializable {
    private static final long serialVersionUID = -6712346827530356247L;
    private Integer initialized;
    private String nickname;
    private String sex;
    private String birthday;
    private String avatarUrl;
    private String rtProv;
    private String rtCity;
    private Boolean voice;//语音通话权限
    private Boolean video;//视频通话权限
    private Boolean isPunish;
    private Date punishEndTime;
    private Integer msgUnitPrice;
    private Integer voiceChatUnitPrice;
    private Integer videoChatUnitPrice;
    private Boolean isInBlacklist;




    public static UserInfoChatDTO convertFor(ChatListUserInfo chatListUserInfo) {
        UserInfoChatDTO userInfoChatDTO = new UserInfoChatDTO();

        BeanUtils.copyProperties(chatListUserInfo, userInfoChatDTO);

        return userInfoChatDTO;
    }
}
