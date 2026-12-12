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
@TableName(value = "w_chat_message_1", autoResultMap = true)
public class MessageSync {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long groupId;
    private Long fromUid;
    private Long toUid;
    private Integer chatType;
    private String quoteMsgId;
    private String msgId;
    private String msgContent;

    private Integer keyPoint;

    private Integer msgType;
    private Integer opType;
    private String opReason;
    private String position;
    private Integer minutes;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date msgTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    private Double longitude;

    private Double latitude;

    private Integer likeNum;

    private Integer isUnread;
}
