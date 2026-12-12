package com.ruoyi.mixun.constant;

import com.alibaba.fastjson2.annotation.JSONCreator;
import com.baomidou.mybatisplus.annotation.IEnum;


public enum AppleResult implements IEnum<Integer> {

    /**
     * 支付成功
     */
    APPLE_PAY_SUCCESS("支付成功", 0);

    private Integer val;
    private String desc;

    @Override
    public Integer getValue() {
        return val;
    }

    public String getDesc() {
        return desc;
    }

    @JSONCreator
    AppleResult(String desc, Integer val) {
        this.val = val;
        this.desc = desc;
    }
}
