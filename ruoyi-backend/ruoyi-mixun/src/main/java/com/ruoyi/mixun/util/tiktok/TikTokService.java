package com.ruoyi.mixun.util.tiktok;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.enums.PlatTypeEnum;
import com.ruoyi.mixun.model.MiniAppInfo;
import com.ruoyi.mixun.exception.MiniAppInfoNotExistException;
import com.ruoyi.mixun.service.business.MiniAppInfoDao;
import com.ruoyi.mixun.util.HttpKit;
import com.ruoyi.mixun.util.tiktok.dto.TikTokAccessTokenDTO;
import com.ruoyi.mixun.util.tiktok.dto.TikTokSessionKeyDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.util.tiktok.TikTokService")
@Slf4j
public class TikTokService {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.tiktok-enabled:false}")
    private boolean integrationEnabled;

    private static final String ACCESS_TOKEN_URL = "https://developer.toutiao.com/api/apps/v2/token";
    private static final String CODE2SESSION_URL = "https://developer.toutiao.com/api/apps/v2/jscode2session";
    @Value("${tiktok.miniprogram.appid:}")
    private String tiktokMiniProgramAppId;
    @Value("${tiktok.miniprogram.secret:}")
    private String tiktokMiniProgramSecret;
    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private MiniAppInfoDao miniAppInfoDao;


    /**
     * 获取抖音服务api调用凭证->accessToken
     */
    public String getAccessTokenFrom() {
        requireIntegration();
        RBucket<String> accessTokenCache = redissonClient.getBucket(RedisKeys.R1_TIKTOK_ACCESS_TOKEN);
        if (accessTokenCache.isExists()) {
            String accessToken = accessTokenCache.get();

            return accessToken;
        }
        //TODO 这里考虑定时去刷新，不然这里会并发刷新导致token不是最新的而只有5分钟有效期
        TikTokAccessTokenDTO accessTokenDTO = getAccessTokenFromTikTok();
        if (null == accessTokenDTO || StringUtils.isBlank(accessTokenDTO.getAccessToken())) {
            return null;
        }
        //有效期是2小时，这边设置一个小时过期提前重新更新accesstoken
        accessTokenCache.trySet(accessTokenDTO.getAccessToken(), 1, TimeUnit.HOURS);

        return accessTokenDTO.getAccessToken();
    }

    private TikTokAccessTokenDTO getAccessTokenFromTikTok() {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("appid", tiktokMiniProgramAppId);
        jsonObject.put("secret", tiktokMiniProgramSecret);
        jsonObject.put("grant_type", "client_credential");

        TikTokAccessTokenDTO tikTokAccessTokenDTO = new TikTokAccessTokenDTO();
        String response = null;
        try {
            response = HttpKit.post(ACCESS_TOKEN_URL, jsonObject.toJSONString());
        } catch (Exception e) {

        }
        if (log.isInfoEnabled()) {

        }

        if (StringUtils.isBlank(response)) {
            // 返回为空

            return null;
        }

        JSONObject result = JSONObject.parseObject(response);
        if (null == result || result.getIntValue("err_no") != 0) {
            // 返回为空

            return null;
        }

        tikTokAccessTokenDTO.setAccessToken(result.getJSONObject("data").getString("access_token"));
        tikTokAccessTokenDTO.setExpiresTime(result.getJSONObject("data").getInteger("expires_in"));
        return tikTokAccessTokenDTO;

    }

    public TikTokSessionKeyDTO getSessionKey(String code, String appId) {
        requireIntegration();

        MiniAppInfo miniAppInfo = miniAppInfoDao.getMiniAppInfo(appId, PlatTypeEnum.TIKTOK_PLITTLE_APP.getValue());
        if (null == miniAppInfo) {
            throw new MiniAppInfoNotExistException();
        }

        JSONObject param = new JSONObject();
        param.put("appid", miniAppInfo.getAppId());
        param.put("secret", miniAppInfo.getAppSecret());
        param.put("code", code);
        param.put("anonymous_code", "");


        TikTokSessionKeyDTO tikTokSessionKeyDTO = new TikTokSessionKeyDTO();
        tikTokSessionKeyDTO.setSuccess(false);
        String response = null;
        try {
            response = HttpKit.post(CODE2SESSION_URL, param.toJSONString());
            log.info("获取tiktok session_key 返回:{}", response);
        } catch (Exception e) {
            log.warn("获取tiktok session_key异常:code:{}, exception:{}", code, e);
            return tikTokSessionKeyDTO;
        }
        if (StringUtils.isBlank(response)) {
            // 返回为空
            log.warn("获取tiktok session_key返回为空");
            return tikTokSessionKeyDTO;
        }

        JSONObject result = JSONObject.parseObject(response);
        if (null == result || result.getIntValue("err_no") != 0) {
            // 返回为空
            log.warn("获取tiktok session_key失败:{}", result);
            return tikTokSessionKeyDTO;
        }
        return TikTokSessionKeyDTO.builder()
                .errNo(result.getInteger("err_no"))
                .errTips(result.getString("err_tips"))
                .success(true)
                .openId(result.getJSONObject("data").getString("openid"))
                .unionId(result.getJSONObject("data").getString("unionid"))
                .sessionKey(result.getJSONObject("data").getString("session_key"))
                .anonymousOpenId(result.getJSONObject("data").getString("anonymous_openid"))
                .build();

    }


    private void requireIntegration() {
        if (!integrationEnabled || org.apache.commons.lang3.StringUtils.isBlank(tiktokMiniProgramAppId) || org.apache.commons.lang3.StringUtils.isBlank(tiktokMiniProgramSecret)) throw new com.ruoyi.mixun.exception.CustomException("抖音登录暂未启用或未配置");
    }
}
