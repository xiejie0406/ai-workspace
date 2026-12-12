package com.ruoyi.mixun.chat.constant;

public enum WalletLogTypeEnum {
    OUTCOME(1, "支出"),
    INCOME(2, "收入");


    private int type;
    private String name;

    WalletLogTypeEnum(int type, String name) {
        this.type = type;
        this.name = name;
    }

    public int getType() {
        return type;
    }

    public String getName() {
        return name;
    }

}
