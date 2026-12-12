package com.ruoyi.mixun.common.enums;

public enum RechargeChannelEnum {
    ALIPAY(1, "支付宝"),
    WECHAT(2, "微信"),
    TIKTOK(3, "抖音支付"),

    APPLE(6, "苹果支付");

    private int value;
    private String name;

    RechargeChannelEnum(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return value;
    }

    public String getName() {
        return name;
    }
}
