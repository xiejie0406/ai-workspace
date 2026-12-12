package com.ruoyi.mixun.util.weixin;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.ruoyi.mixun.util.HttpKit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 微信登录API
 *
 * @author junjay
 */
@Lazy
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.util.weixin.WxLogin")
@ConfigurationProperties(prefix = "wx.login")
public class WxLogin {

    private static final String ACCESS_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token?appid=%s&secret" +
            "=%s&code=%s&grant_type=authorization_code";

    private static final String USERINFO_URL = "https://api.weixin.qq.com/sns/userinfo?access_token=%s&openid=%s";

    private String appId;
    private String secret;

    public WxLoginResultDTO getAccessToken(String code) throws IOException {
        String url = String.format(ACCESS_TOKEN_URL, appId, secret, code);
        String response = HttpKit.get(url);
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
    }

    public WxUserInfoResultDTO getUserInfo(String accessToken, String openId) throws IOException {
        String url = String.format(USERINFO_URL, accessToken, openId);
        String response = HttpKit.get(url);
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
    }


}
