package com.ruoyi.mixun.constant;

public class AuditStatus {
    /**
     * 没填，不需要审核
     */
    public static final Integer NO_AUDIT = -1;
    /**
     * 待审核
     */
    public static final Integer AUDIT_WAIT = 0;
    /**
     * 审核通过
     */
    public static final Integer AUDIT_PASS = 1;
    /**
     * 审核不通过
     */
    public static final Integer AUDIT_NOT_PASS = 2;
    /**
     * 用户撤销
     */
    public static final Integer AUDIT_USER_CANCEL = 3;
    /**
     * 审核结果有嫌疑
     */
    public static final Integer AUDIT_SUSPECT = 4;
}
