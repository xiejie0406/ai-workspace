package com.ruoyi.mixun.chat.constant;

public enum FundSource {
    /************************** 支出 code用负数  *********************************/
    /**
     * 解锁用户
     */
    UNBLOCK_USER(-1, "解锁用户"),

    /**
     * 赠送币过期
     */
    FREE_COIN_EXPIRED(-2, "赠送币过期"),

    /**
     * 设置问答
     */
    SET_QA_EXPIRED(-3, "设置问答"),

    /**
     * 查看我的记录
     */
    LOOK_ME_RECORD(-4, "获取谁看我列表"),

    /**
     * 免费币过期
     */
    FREE_POINTS_EXPIRE(-5, "免费币过期"),

    CHAT_EXPIRE(-6, "聊天"),


    /**************************  收入 code用正数  *********************************/
    /**
     * 充值积分
     */
    RECHARGE(1, "充值"),

    /**
     * 签到赠送积分
     */
    ATTENDANCE(2, "签到赠送"),

    /**
     * 邀请收益
     */
    INVITE_REVENUE(3, "邀请收益"),

    /**
     * 提现
     */
    WITHDRAW(4, "提现"),
    ;


    private final int code;
    private final String typeName;

    FundSource(int code, String typeName) {
        this.code = code;
        this.typeName = typeName;
    }

    public int getCode() {
        return code;
    }

    public String getTypeName() {
        return typeName;
    }

    public static FundSource getByCode(Integer code) {
        for (FundSource item : FundSource.class.getEnumConstants()) {
            if (item.getCode() == code) {
                return item;
            }
        }
        return null;
    }
}
