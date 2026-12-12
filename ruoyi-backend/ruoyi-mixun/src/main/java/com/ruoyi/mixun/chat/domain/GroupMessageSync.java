package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.util.Date;

@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "w_chat_group_message", autoResultMap = true)
public class GroupMessageSync {

    @TableId(type = IdType.AUTO)
    private Long id;
    // 群ID
    private Long groupId;
    // 发消息用户ID
    private Long fromUid;

    private Long relatedUid;
    // 消息ID
    private String msgId;
    // 引用消息ID
    private String quoteMsgId;
    // 消息类型：1-文字消息，2-语音消息，3-语音通话，4-视频通话
    private Integer msgType;
    // 操作类型：1-发送，2-呼叫，3-通话，4-挂断
    private Integer opType;
    // 操作原因
    private String opReason;
    // 通话分钟数
    private Integer minutes;
    // 消息内容
    private String msgContent;

    private Integer keyPoint;
    // 消息时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date msgTime;
    // 创建时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
    // 点赞数
    private Integer likeNum;

    private Integer isUnread;

}
