package com.ruoyi.mixun.dto;

import lombok.*;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class TikTokPayCallbackResult implements Serializable {

    private static final long serialVersionUID = 8679855609583649737L;
    //Unix 时间戳，10 位
    private Long timestamp;
    private String nonce;
    private MsgData msg;
    //回调类型标记，支付成功回调为"payment"
    private String type;
    private String msgSignature;

    @Data
    public static class MsgData implements Serializable {
        private String appid;
        //开发者侧的订单号
        private String cpOrderno;
        //抖音侧订单号
        private String orderId;
        //预下单时开发者传入字段
        private String cpExtra;
        //way 字段中标识了支付渠道： 1-微信支付，2-支付宝支付，10-抖音支付
        private String way;
        //支付渠道侧单号
        private String channelNo;
        //支付渠道侧PC单号，支付页面可见
        private String paymentOrderNo;
        private Integer totalAmount;
        private String status;
        //支付时间，Unix 时间戳，10 位
        private Long paidAt;
        private String sellerUid;
    }
}
