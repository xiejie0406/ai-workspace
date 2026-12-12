package com.ruoyi.mixun.security;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.service.business.IUserOnlineService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.ruoyi.mixun.util.TokenUtil.HTTP_HEADER_TOKEN_KEY;
import static com.ruoyi.mixun.util.TokenUtil.HTTP_HEADER_TOKEN_KEY_H5;

/**
 * Token校验拦截器
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.security.TokenInterceptor")
@Slf4j
public class TokenInterceptor implements HandlerInterceptor {

    @Value("${crypto.response.encrypt.enabled:false}")
    private boolean responseEncrypted;
    @Autowired
    private Crypto crypto;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private UserTokenOperator userTokenOperator;
//    @Autowired
//    private UserPunishService userPunishService;
    @Autowired
    private IUserOnlineService userOnlineService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String h5Token = getH5Token(request.getHeader(HTTP_HEADER_TOKEN_KEY_H5.toLowerCase()));
        String appToken = request.getHeader(HTTP_HEADER_TOKEN_KEY);
        // 加密的h5 token为空时，则获取app token
        String token = StringUtils.isBlank(h5Token) ? appToken : h5Token;
        String cacheKey = RedisKeys.LOGIN_TOKEN_PREFIX + token;

        if (StringUtils.isEmpty(token) || !redissonClient.getBucket(cacheKey).isExists()) {


            Result<Void> result = Result.failure(ResultStatusEnum.UNAUTHORIZED.getCode(), "尚未登录");
            response.setHeader("Content-Type", "application/json; charset=UTF-8");
            // 值为null也返回
            String data = JSON.toJSONString(result, SerializerFeature.WriteMapNullValue);
//            String data = JSON.toJSONString(result);
            if (responseEncrypted) {
                data = crypto.encrypt(data);
            }
            response.getWriter().write(data);
            return false;
        }

        //TODO 统计在线
        Long uid = userTokenOperator.getUidByToken(token);
//        userOnlineService.updateOnlineStatus(uid); // 异步调用
        RMapCache<String, Integer> mapCache = redissonClient.getMapCache(RedisKeys.USER_ONLINE_PREFIX);
        String key = uid.toString();
        // 将值放入缓存，并设置过期时间。如果键已存在，则更新过期时间
        mapCache.put(key, 1, 30, TimeUnit.MINUTES);

        // 检查是否有登录权限，带了token的接口，全局判断是否处罚禁登了，禁登了则及时不能请求接口
//        checkCanLogin(request);
        return true;
    }

    private void checkCanLogin(HttpServletRequest request) {
        // 没有token没有登录不做权限校验
        String token = request.getHeader(HTTP_HEADER_TOKEN_KEY.toLowerCase());
        if (org.apache.commons.lang3.StringUtils.isBlank(token)) {
            return;
        }
        Long uid = null;
        try {
            uid = userTokenOperator.getUidByToken(token);
            if (uid == null) {
                throw new CustomException("请重新登录");
            }
        } catch (Exception e) {
        }
        if (Objects.isNull(uid)) {
            return;
        }
//        if (!userPunishService.enableLogin(uid)) {
        // 禁止登录, 返回401
//            throw new CustomException(HttpStatus.UNAUTHORIZED, "获取用户账户异常");
//        }
    }

    protected String getH5Token(String tokenCrypt) {
        if (StringUtils.isBlank(tokenCrypt)) {
            return null;
        }
        byte[] decodeBytes = Base64.getDecoder().decode(tokenCrypt);
        byte[] decryptBytes = crypto.decrypt(decodeBytes);
        String token = new String(decryptBytes, StandardCharsets.UTF_8);
        return token;
    }

}
