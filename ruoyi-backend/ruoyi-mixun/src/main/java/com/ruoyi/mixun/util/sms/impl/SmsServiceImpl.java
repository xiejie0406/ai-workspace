package com.ruoyi.mixun.util.sms.impl;

import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.util.sms.SmsService;
import com.ruoyi.mixun.util.sms.provider.SmsProvider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.util.sms.impl.SmsServiceImpl")
@Slf4j
public class SmsServiceImpl implements SmsService {

    @Value("${sms.validation-time-in-seconds:300}")
    private long validationTimeInSeconds;

    @Value("${spring.profiles.active:local}")
    private String activeProfile;

    @Value("${mixun.external.sms-enabled:false}")
    private boolean externalSmsEnabled;

//    @Autowired
//    private AppService appService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    @Qualifier("com.ruoyi.mixun.util.sms.provider.AliYunSmsProvider")
    private SmsProvider smsProvider;
    //    @Autowired
//    private UserMobileBlacklistService userMobileBlacklistService;
//    @Autowired
//    private AppSmsTestMobileService fixedSmsCodeMobileService;

    private static final String DEFAULT_FIXED_SMS_CODE = "1111";

    @Override
    public boolean send(String mobile, Integer type) {
        if (!externalSmsEnabled) {
            throw new CustomException("真实短信未启用，请使用本地验收账号密码登录");
        }
        if (mobile.isBlank()){
            return false;
        }

//        boolean fixedVerifyCode = fixedSmsCodeMobileService.isFixedSmsCodeMobile(mobile);
//        String smsCode;
//        if (fixedVerifyCode || !"prod".equalsIgnoreCase(activeProfile)) { // 固定验证码列表 或 开发环境，验证码为1111
//            smsCode = getFixedSmsCode();
//        } else {
//            smsCode = generateVerifyCode();
//        }
//        // 生产环境 且 不在固定验证码列表内，才发短信
//        if ("prod".equalsIgnoreCase(activeProfile) && !fixedVerifyCode) {
//            if (log.isInfoEnabled()) {
//                log.info("发送短信 ==> mobile={}, smsCode={}", mobile, smsCode);
//            }
//            smsProvider.send(mobile, smsCode, type);
//        }
//
//        // 短信验证码写入缓存，待后续验证使用
//        String cacheKey = RedisKeys.SMS_CODE_PREFIX + mobile;
//        redissonClient.getBucket(cacheKey).set(smsCode, validationTimeInSeconds, TimeUnit.SECONDS);
        String smsCode;
        smsCode = generateVerifyCode();
        smsProvider.send(mobile,smsCode,type);
        // 短信验证码写入缓存，待后续验证使用
        String cacheKey = RedisKeys.SMS_CODE_PREFIX + mobile;
        redissonClient.getBucket(cacheKey).set(smsCode,validationTimeInSeconds,TimeUnit.SECONDS);
        return true;
    }

    @Override
    public Boolean check(String mobile, String input) {

        //        添加测试账号
//        if(mobile.equals("15888888887")){
//            return true;
//        }
        if (StringUtils.isEmpty(input)) {
            return false;
        }
        String cacheKey = RedisKeys.SMS_CODE_PREFIX + mobile;
        Object o = redissonClient.getBucket(cacheKey).get();
        if(Objects.isNull(o)){
            throw new CustomException("请先获取短信验证码！");
        }
        Validate.notNull(o, "请先获取短信验证码！");
        String value = o.toString();

        boolean result = input.equalsIgnoreCase(value);
        if (result) { // 验证通过，在缓存中删除
            remove(mobile);
        }

        return result;
    }

    @Override
    public void remove(String mobile) {
        String cacheKey = RedisKeys.SMS_CODE_PREFIX + mobile;
        redissonClient.getBucket(cacheKey).delete();
    }

    /**
     * 生成短信验证码，4位，范围: [1000, 9999]
     *
     * @return
     */
    private String generateVerifyCode() {
        // 正式环境随机生成
        return String.valueOf(RandomUtils.nextInt(1000, 10000));
    }

    private String getFixedSmsCode() {
//        String fixedSmsCode = appService.getAppDictionaryItemByKey("sms", "fixedSmsCode");
        String fixedSmsCode = "1111";
        if (StringUtils.isBlank(fixedSmsCode)) {
            fixedSmsCode = DEFAULT_FIXED_SMS_CODE;
        }
        return fixedSmsCode;
    }
}
