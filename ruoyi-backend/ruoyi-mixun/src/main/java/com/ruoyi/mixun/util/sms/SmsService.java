package com.ruoyi.mixun.util.sms;

/**
 * 短信验证码服务接口
 *
 * @author junjay
 */
public interface SmsService {

    /**
     * 发送短信验证码
     *
     * @param mobile 手机号
     * @return 6位数字验证码
     */
    boolean send(String mobile, Integer type);

    /**
     * 短信验证码校验
     *
     * @param mobile
     * @param input
     * @return
     */
    Boolean check(String mobile, String input);

    /**
     * 删除Redis中的短信验证码
     *
     * @param mobile
     */
    void remove(String mobile);
}
