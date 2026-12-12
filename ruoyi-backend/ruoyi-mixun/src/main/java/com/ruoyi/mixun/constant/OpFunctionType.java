package com.ruoyi.mixun.constant;

public enum OpFunctionType {
    LOGIN,
    CHAT,
    WITHDRAW;


    /**
     * 发送消息
     */
    public static final int SEND_MSG = 1;
    /**
     * 呼叫
     */
    public static final int CALL = 2;
    /**
     * 通话中（计费点）
     */
    public static final int ON_CALL = 3;
    /**
     * 挂断
     */
    public static final int HANG_UP = 4;
    /**
     * 接通
     */
    public static final int SWITCH_ON = 5;
}
