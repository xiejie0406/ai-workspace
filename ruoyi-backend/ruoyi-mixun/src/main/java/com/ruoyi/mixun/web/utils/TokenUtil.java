package com.ruoyi.mixun.web.utils;


import com.ruoyi.mixun.util.crypto.MD5Util;

import static com.ruoyi.mixun.common.constant.RedisKeys.LOGIN_TOKEN_PREFIX;
import static com.ruoyi.mixun.common.constant.RedisKeys.LOGIN_UID_PREFIX;

public class TokenUtil {

    /**
     * token在http header中的标识
     */
    public static final String HTTP_HEADER_TOKEN_KEY = "X-App-Token";

    /**
     * 公参
     */
    public static final String HTTP_HEADER_COMMON_INFO = "X-App-Common";

    /**
     * H5页面token在http header中的标识
     */
    public static final String HTTP_HEADER_TOKEN_KEY_H5 = "X-Token";



    /**
     * token默认过期时间：7天
     */
    public static final long LOGIN_TOKEN_EXPIRE_TIME = 86400L * 7;

    /**
     * 根据用户uid产生登录token
     *
     * @param uid
     * @return
     */
    public static String generateUserLoginToken(Long uid) {
        byte[] bytes = new byte[32]; new java.security.SecureRandom().nextBytes(bytes);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * 拼接 token 的 cache key
     *
     * @param token
     * @return
     */
    public static String getTokenCacheKey(String token) {
        return LOGIN_TOKEN_PREFIX + token;
    }

    /**
     * 拼接登录 uid 的 cache key
     *
     * @param uid
     * @return
     */
    public static String getLoginUidCacheKey(Long uid) {
        return LOGIN_UID_PREFIX + uid;
    }

}
