package com.ruoyi.mixun.common.enums;

public enum PlatTypeEnum {
    WX_PLITTLE_APP(1, "微信小程序"),
    TIKTOK_PLITTLE_APP(2, "抖音小程序"),
    WX_H5(3, "微信h5应用"),
    APP(4, "APP应用");

    private int type;
    private String name;

    PlatTypeEnum(int type, String name) {
        this.type = type;
        this.name = name;
    }
    public Integer getValue() {
        return type;
    }

    public String getName() {
        return name;
    }
}
