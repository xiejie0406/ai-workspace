package com.ruoyi.mixun.feignclient.param;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class AddRevenueParam implements Serializable {

    private String outgoingUserId; // 出账方业务用户id，字符串类型，带业务前缀，mgc_a_108329
    private String incomingUserId; // 入账方业务用户id，字符串类型，带业务前缀，209235
    private Integer type; // 增加收益的类型，详见在一起项目的FundSource类
    private String relatedId; // 业务关联的数据主键ID，比如消息扣费场景，则为message_sync表的主键id，具体参考在一起项目
    private String businessId; // 业务ID，比如消息扣费场景，则为rongcloud_msg_id，具体参考在一起项目
    private Integer diamondAmount; // 增加的充值钻石数
    private Integer freeDiamondAmount; // 增加的免费钻石数
    private String detail; // 具体详情描述
    private Long giftId; // 礼物id


}
