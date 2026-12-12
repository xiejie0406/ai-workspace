package com.ruoyi.mixun.util;

import cn.hutool.crypto.symmetric.AES;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 用户数据加解密工具
 * 与mysql函数加解密一致
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.util.UserInfoSecretUtil")
public class UserInfoSecretUtil {

    /**
     * 用户敏感数据DB存储秘钥
     */
    private static String KEY_SEED;
    private static SecretKeySpec SENSITIVE_SECRET_KEY;

    @Value("${mixun.data.encryption-key:${sensitive-secret-key:}}")
    public void setKeySeed(String keySeed) {
        if (StringUtils.isBlank(keySeed)) {
            UserInfoSecretUtil.KEY_SEED = null;
            UserInfoSecretUtil.SENSITIVE_SECRET_KEY = null;
            return;
        }
        byte[] keyBytes = keySeed.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) throw new IllegalStateException("业务资料加密密钥长度必须为16、24或32字节");
        UserInfoSecretUtil.KEY_SEED = keySeed;
        UserInfoSecretUtil.SENSITIVE_SECRET_KEY = new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * 加密
     */
    public static String encrypt(String data) {
        if (StringUtils.isBlank(data)) {
            return null;
        }
        requireKey();
        AES aes = new AES(UserInfoSecretUtil.SENSITIVE_SECRET_KEY);
        return aes.encryptBase64(data);
    }

    /**
     * 解密
     */
    public static String decrypt(String base64Str) {
        if (StringUtils.isBlank(base64Str)) {
            return null;
        }
        requireKey();
        AES aes = new AES(UserInfoSecretUtil.SENSITIVE_SECRET_KEY);
        byte[] aesbyte = Base64.getDecoder().decode(base64Str);
        return aes.decryptStr(aesbyte);
    }

    private static void requireKey() {
        if (SENSITIVE_SECRET_KEY == null) throw new com.ruoyi.mixun.exception.CustomException("业务资料加解密未配置，不能读取或写入加密资料");
    }

}
