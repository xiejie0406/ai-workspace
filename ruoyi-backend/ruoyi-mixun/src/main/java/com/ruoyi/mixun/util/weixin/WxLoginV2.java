package com.ruoyi.mixun.util.weixin;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.AppInfo;
import com.ruoyi.mixun.model.MiniAppInfo;
import com.ruoyi.mixun.service.business.AppInfoService;
import com.ruoyi.mixun.service.business.MiniAppInfoDao;
import com.ruoyi.mixun.util.HttpUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.util.weixin.WxLoginV2")
@Slf4j
public class WxLoginV2 {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.wechat-enabled:false}")
    private boolean integrationEnabled;

    private static final String ACCESS_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token?appid=%s&secret" +
            "=%s&code=%s&grant_type=authorization_code";

    private static final String USERINFO_URL = "https://api.weixin.qq.com/sns/userinfo?access_token=%s&openid=%s";

    @Autowired
    private AppInfoService appInfoService;
    @Autowired
    private MiniAppInfoDao miniAppInfoDao;

    public WxLoginResultDTO getAccessToken(CommonParam commonParam, String code) throws IOException {
        requireIntegration();
        MiniAppInfo miniAppInfo = miniAppInfoDao.getMiniAppInfo(commonParam.getMiniAppId(), commonParam.getPlatType());

        String url = String.format(ACCESS_TOKEN_URL, miniAppInfo.getAppId(), miniAppInfo.getAppSecret(), code);
        try {
            String response = HttpUtils.httpGet(url);
            JSONObject json = JSON.parseObject(response);

            WxLoginResultDTO result = new WxLoginResultDTO();
            if (json.containsKey("errcode")) {
                result.setSuccess(false);
                result.setErrCode(json.getInteger("errcode"));
                result.setErrMsg(json.getString("errmsg"));
            } else {
                result.setSuccess(true);
                result.setAccessToken(json.getString("access_token"));
                result.setExpiresIn(json.getInteger("expires_in"));
                result.setRefreshToken(json.getString("refresh_token"));
                result.setOpenId(json.getString("openid"));
                result.setScope(json.getString("scope"));
                result.setUnionId(json.getString("unionid"));
            }
            return result;
        } catch (IOException e) {

            throw e;
        }
    }

    public WxUserInfoResultDTO getUserInfo(String accessToken, String openId) throws IOException {
        requireIntegration();
        String url = String.format(USERINFO_URL, accessToken, openId);
        try {
            String response = HttpUtils.httpGet(url);
            JSONObject json = JSON.parseObject(response);

            WxUserInfoResultDTO result = new WxUserInfoResultDTO();
            if (json.containsKey("errcode")) {
                result.setSuccess(false);
                result.setErrCode(json.getInteger("errcode"));
                result.setErrMsg(json.getString("errmsg"));
            } else {
                result.setSuccess(true);
                result.setOpenId(json.getString("openid"));
                result.setNickname(json.getString("nickname"));
                result.setSex(json.getInteger("sex"));
                result.setProvince(json.getString("province"));
                result.setCity(json.getString("city"));
                result.setCountry(json.getString("country"));
                result.setHeadImgUrl(json.getString("headimgurl"));
                result.setUnionId(json.getString("unionid"));
            }
            return result;
        } catch (IOException e) {
            log.error("请求微信userinfo api出现异常", e);
            throw e;
        }
    }

    private void requireIntegration() {
        if (!integrationEnabled) throw new com.ruoyi.mixun.exception.CustomException("微信登录暂未启用");
    }
}
