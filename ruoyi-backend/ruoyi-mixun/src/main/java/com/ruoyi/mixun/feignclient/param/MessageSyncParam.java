package com.ruoyi.mixun.feignclient.param;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@Data
@NoArgsConstructor
public class MessageSyncParam implements Serializable {

    private String sendUserId; // 发送者uid，mgc_b_108329
    private String recvUserId; // 接受者uid
    private String msgId; // 消息id
    private String rcId; // 融云消息ID/音视频房间ID
    private Integer msgType; // 1-文字消息，2-语音消息，3-音频通话，4-视频通话
    private Integer opType; // 1-消息发送，2-通话呼叫，3-通话扣费，4-通话挂断
    private String opReason;
    private String position;
    private Integer minutes; // 通话扣费分钟数
    private Date msgTime; // 消息发送时间

    private Integer myBid = 2; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑

}
