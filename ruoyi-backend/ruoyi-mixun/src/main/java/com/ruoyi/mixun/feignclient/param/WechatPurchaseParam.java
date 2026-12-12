package com.ruoyi.mixun.feignclient.param;


import com.ruoyi.mixun.common.constant.UidConfig;
import lombok.Data;

@Data
public class WechatPurchaseParam {

    private Long uid;
    private String consumerNickname;
    private Integer price;
    private Long myUid;
    private Integer myBid =  UidConfig.BID; // 1-在一起，2-卓勤项目app，3-浩天项目app，根据bid区分推荐逻辑
}
