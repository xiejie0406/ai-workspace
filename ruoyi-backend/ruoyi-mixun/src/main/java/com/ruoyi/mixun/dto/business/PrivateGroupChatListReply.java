package com.ruoyi.mixun.dto.business;

import com.ruoyi.mixun.model.ChatUserList;
import com.ruoyi.mixun.model.Userinfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class PrivateGroupChatListReply extends ChatUserList {

    @ApiModelProperty("用户信息")
    private Userinfo userinfo;

    @ApiModelProperty("未读消息数")
    private Integer unreadNum;

    @ApiModelProperty("总的未读消息数")
    private Integer unreadCount;

}
