package com.ruoyi.mixun.constant;

public enum WithdrawStatus {
    TRANSIT(0, "处理中"),
    SUCCESS(1, "成功"),
    FAILURE(2, "失败"),
    SPECIAL_TRANSIT(3, "终止发放"),
    DELAY(4,"待重试")
    ;


    private Integer type;
    private String name;

    WithdrawStatus(Integer type, String name) {
        this.type = type;
        this.name = name;
    }

    public static String getValue(Integer type) {
        WithdrawStatus[] carTypeEnums = values();
        for (WithdrawStatus carTypeEnum : carTypeEnums) {
            if (carTypeEnum.getType().equals(type)) {
                return carTypeEnum.getName();
            }
        }
        return null;
    }

    public static Integer getType(String desc) {
        WithdrawStatus[] carTypeEnums = values();
        for (WithdrawStatus carTypeEnum : carTypeEnums) {
            if (carTypeEnum.name().equals(desc)) {
                return carTypeEnum.getType();
            }
        }
        return null;
    }

    private Integer getType() {
        return this.type;
    }

    public String getName() {
        return name;
    }
}
