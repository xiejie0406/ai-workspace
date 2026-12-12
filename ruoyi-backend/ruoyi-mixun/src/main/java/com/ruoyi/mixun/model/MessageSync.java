package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.util.Date;

@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "w_chat_message_1", autoResultMap = true)
public class MessageSync extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    @ApiModelProperty(value = "群ID")
    private Long groupId;
    @ApiModelProperty(value = "发送消息用户ID")
    private Long fromUid;
    @ApiModelProperty(value = "消息接收用户Id")
    private Long toUid;
    @ApiModelProperty(value = "聊天类型：1私聊 2群聊 3广播 4圈子聊")
    private Long chatType;
    @ApiModelProperty(value = "引用消息ID")
    private String quoteMsgId;
    @ApiModelProperty(value = "消息ID，全局唯一，用于判重")
    private String msgId;
    @ApiModelProperty(value = "消息内容")
    private String msgContent;
    @ApiModelProperty(value = "重点消息 1是")
    private Integer keyPoint;
    @ApiModelProperty(value = "消息类型：1-文字消息，2-语音消息，3-语音通话，4-视频通话")
    private Integer msgType;
    @ApiModelProperty(value = "操作类型：1-发送，2-呼叫，3-通话，4-挂断")
    private Integer opType;
    @ApiModelProperty(value = "操作原因")
    private String opReason;
    @ApiModelProperty(value = "进入聊天的位置: index-主页, prompt-系统推荐, message-消息列表")
    private String position;
    @ApiModelProperty(value = "通话分钟数")
    private Integer minutes;
    @Excel(name = "消息时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "消息时间")
    private Date msgTime;

    @Excel(name = "消息时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "经度")
    private Double longitude;

    @ApiModelProperty(value = "纬度")
    private Double latitude;

    @ApiModelProperty(value = "点赞数")
    private Integer likeNum;

    @ApiModelProperty(value = "是否未读 1是0否")
    private Integer isUnread;


}
