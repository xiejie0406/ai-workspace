package com.ruoyi.mixun.common.constant;

public enum ResultStatusEnum {

    /*
     * 通用返回码
     */
    SUCCESS(0, "OK"),
    FAIL(-1, "失败"),
    BAD_REQUEST(400, "错误的请求"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "找不到资源"),
    INTERNAL_ERROR(500, "内部错误"),
    VERSION_TOO_LOW(900, "当前应用的版本过低，请升级APP"),
    TOO_MANY_REQUEST(901,"操作太频繁了,请稍后重试"),


    USER_LOGIN_ERROR(1002, "用户登录异常"),


    WALLET_NOT_EXIST(2005, "账户钱包信息不存在"),

    /********************************* 小程序相关 *******************************/
    MINI_APP_INFO_NOT_EXIST(4000, "未知小程序"),


    /*
     * 用户相关异常码
     */
    VERIFICATION_CODE_NOT_MATCH(2001, "验证码错误"),
    TOKEN_GENERATION_FAIL(2002, "token生成失败"),
    INVALID_TOKEN(2003, "无效的token"),
    SEX_UNMODIFIABLE(2004, "性别不可修改"),
    USER_NOT_EXIST(2005, "用户不存在"),
    WX_USER_API_ERROR(2006, "微信用户相关API异常"),
    USER_INFO_INIT_FAIL(2007, "用户相关信息初始化失败"),
    USER_AUTH_INFO_EMPTY(2008, "用户实名信息为空"),
    USER_ALBUM_OVER_MAXIMUM(2009, "相册照片数量超过上限"),
    RONGCLOUD_USER_REGISTER_FAIL(2010, "融云注册用户失败"),
    JIGUANG_LOGIN_FAIL(2011, "极光认证登录失败"),
    OPERATION_FORBIDDEN(2012, "操作被限制"),
    DEVICE_EXIST(2013, "对不起，您已经拥有一个账号了，且行且珍惜"),
    MOBILE_EXIST(2014, "该手机号已被其他账号绑定"),
    ID_CARD_SEX_NOT_MATCH(2015, "身份证号与性别不匹配"),
    REG_LIMIT(2016, "对不起，暂时无法注册"),

    CANCEL_WAIT_ING(2017, "注销时间未满，请稍后再试"),

    /*
     * 钱包相关异常码
     */
    RECHARGE_PRODUCT_NOT_EXIST(4001, "充值商品不存在"),
    RECHARGE_ORDER_CREATE_FAIL(4002, "充值单创建失败"),
    RECHARGE_ORDER_NOT_EXIST(4003, "充值单不存在"),
    UNKNOWN_PAY_CHANNEL(4004, "未知的支付方式"),
    BALANCE_NOT_ENOUGH(4005, "余额不足"),
    ALIPAY_NOT_BINDING(4006, "未绑定支付宝"),
    WALLET_BALANCE_NOT_EXIST(4007, "钱包余额对象不存在"),

    /*
     * 关系相关异常码
     */
    FOLLOW_NOT_ALLOWED(5001, "关注不允许"),
    FOLLOW_DUPLICATION_ERROR(5002, "重复关注"),
    BLACKLIST_USER_EXISTED(5003, "用户已在黑名单中"),
    VISIT_NOT_ALLOWED(5004, "访问不允许"),
    UNFOLLOW_NOT_ALLOWED(5005, "取消关注不允许"),

    /*
     * 聊天相关异常码
     */
    RANDOM_CHAT_CREATE_FAIL(6001, "随聊创建失败"),
    RANDOM_CHAT_NOT_EXIST(6002, "随聊不存在"),
    RANDOM_CHAT_INVALID_STATUS(6003, "随聊状态非法"),
    MESSAGE_SYNC_FAIL(6004, "消息同步失败"),
    INVALID_MESSAGE(6005, "无效消息"),

    /*
     * 礼物相关异常码
     */
    INVALID_GIFT_SEND_TARGET(9001, "不合法送礼的对象"),
    GIFT_SEND_FAIL(9002, "发送礼物失败"),
    GIFT_NOT_FOUND(9003, "礼物不存在"),

    /*
     * 短信相关异常
     */
    SMS_EXCEPTION(10001, "短信发送失败"),

    /*
     * 融云相关异常
     */
    RONGCLOUD_INVALID_SIGNATURE(11001, "融云签名校验失败"),

    /*
     * 大珑相关异常
     */
    DALONG_EMPLOYEE_SIGN_FAILURE(12001, "大珑用户签约失败"),
    DALONG_ADD_ORDER_FAILURE(12002, "大珑提现单添加失败"),


    /*
     * 荣誉分任务相关异常
     */
    TASK_NOT_EXIST(13001, "任务不存在"),
    TASK_CAN_NOT_GET_REWAED(13002, "当前任务不可领取"),

    ;

    Integer code;
    String message;

    ResultStatusEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
