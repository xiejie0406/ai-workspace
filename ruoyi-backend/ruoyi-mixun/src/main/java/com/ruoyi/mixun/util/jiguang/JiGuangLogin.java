package com.ruoyi.mixun.util.jiguang;

import com.alibaba.fastjson.JSON;
import com.google.common.collect.Maps;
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
import java.util.Map;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.util.jiguang.JiGuangLogin")
@Slf4j
public class JiGuangLogin {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.jiguang-login-enabled:false}")
    private boolean integrationEnabled;


    private static final String LOGIN_TOKEN_VERIFY_API = "https://api.verification.jpush.cn/v1/web/loginTokenVerify";

    @Autowired
    private JiGuangConfig jiGuangConfig;
    @Autowired
    private AppInfoService appInfoService;
    @Autowired
    private MiniAppInfoDao miniAppInfoDao;

    public JiGuangVerifyResult loginTokenVerify(String loginToken, String exID) throws IOException {
        requireIntegration();
        /*Map<String, Object> data = Maps.newHashMap();
        data.put("loginToken", loginToken);
        data.put("exID", exID);

        String resp = HttpUtils.httpPostWithBasicAuth(LOGIN_TOKEN_VERIFY_API, jiGuangConfig.getKey(),
                jiGuangConfig.getSecret(), HttpUtils.JSON, JSON.toJSONString(data));
        if (log.isInfoEnabled()) {

        }*/
        String resp = null;
        return JSON.parseObject(resp, JiGuangVerifyResult.class);
    }

    public JiGuangVerifyResult loginTokenVerify(String loginToken, String exID, CommonParam commonParam) throws IOException {
        requireIntegration();
        if (commonParam == null) {
            return loginTokenVerify(loginToken, exID);
        }

        String pkg = commonParam.getPkg();
        //todo 获取app配置的激光参数
        MiniAppInfo miniAppInfo = miniAppInfoDao.getMiniAppInfo(commonParam.getMiniAppId(), commonParam.getPlatType());

        Map<String, Object> data = Maps.newHashMap();
        data.put("loginToken", loginToken);
        data.put("exID", exID);

        String resp = HttpUtils.httpPostWithBasicAuth(LOGIN_TOKEN_VERIFY_API, miniAppInfo.getJiguangKey(),
                miniAppInfo.getJiguangSecret(), HttpUtils.JSON, JSON.toJSONString(data));
        if (log.isInfoEnabled()) {

        }
        return JSON.parseObject(resp, JiGuangVerifyResult.class);
    }

    public String decryptPhone(String encryptedPhone) throws Exception {
        requireIntegration();
        return JiGuangRSAUtils.decrypt(encryptedPhone, jiGuangConfig.getPrivateKey());
    }


    private void requireIntegration() {
        if (!integrationEnabled) throw new com.ruoyi.mixun.exception.CustomException("极光登录暂未启用");
    }
}
