package com.ruoyi.mixun.dto.business;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.mixun.model.ChatGroupMsgNotice;
import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@ApiModel
@NoArgsConstructor
public class GroupMessageListReply extends ChatGroupMsgNotice {

    @Excel(name = "群聊名称")
    private String groupName;

    @Excel(name = "群头像URL")
    private String icon;

}
