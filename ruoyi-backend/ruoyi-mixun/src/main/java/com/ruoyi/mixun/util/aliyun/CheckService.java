package com.ruoyi.mixun.util.aliyun;


import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.http.HttpResponse;
import org.apache.http.util.EntityUtils;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.util.aliyun.CheckService")
@Slf4j
public class CheckService {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.real-name-enabled:false}")
    private boolean realNameEnabled;


    public boolean idCardUserNameCheck(String idCard, String userName) {
        requireProvider();
        String host = "https://safrvpos.market.alicloudapi.com";
        String path = "/id2meta";
        String method = "GET";
        // 购买后查看appcode：https://market.console.aliyun.com/imageconsole/index.htm?#/bizlist
        String appcode = appCode;
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "APPCODE " + appcode);
        Map<String, String> querys = new HashMap<String, String>();
        querys.put("identifyNum", idCard);
//        querys.put("identifyNumMd5", "identifyNumMd5");
        querys.put("userName", userName);
//        querys.put("userNameMd5", "userNameMd5");


        try {
            /**
             * 重要提示如下:
             * HttpUtils请从
             * https://github.com/aliyun/api-gateway-demo-sign-java/blob/master/src/main/java/com/aliyun/api/gateway/demo/util/HttpUtils.java
             * 下载
             *
             * 相应的依赖请参照
             * https://github.com/aliyun/api-gateway-demo-sign-java/blob/master/pom.xml
             */
            HttpResponse response = HttpUtils.doGet(host, path, method, headers, querys);
            JSONObject jsonObject = JSONObject.parseObject(EntityUtils.toString(response.getEntity()));
            String code = jsonObject.get("code").toString();
            String message = jsonObject.get("message").toString();
            if (!code.equals("200")) {
                throw new RuntimeException("调用阿里云实名检测接口失败，" + message);
            }
            JSONObject data = JSONObject.parseObject(jsonObject.get("data").toString());
            String bizCode = data.get("bizCode").toString();
            if (!bizCode.equals("1")) {
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return true;
    }


    String url = "https://mobile3elements.shumaidata.com/mobile/verify_real_name";
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.real-name-app-code:}")
    private String appCode;


    public boolean idCardMobileUserNameCheck(String idCard, String mobile, String userName) throws Exception {
        requireProvider();
        Map<String, String> params = new HashMap<>();
        params.put("idcard", idCard);
        params.put("mobile", mobile);
        params.put("name", userName);
        String result = postForm(appCode, url, params);
        JSONObject jsonObject = JSONObject.parseObject(result);
        Integer code = jsonObject.getInteger("code");
        if (!code.equals(0)) {
            return false;
        }
        JSONObject result1 = jsonObject.getJSONObject("result");
        Integer res = result1.getInteger("res");
        if (!res.equals(1)) {
            return false;
        }
        return true;
    }

    /**
     * 用到的HTTP工具包：okhttp 3.13.1
     * <dependency>
     * <groupId>com.squareup.okhttp3</groupId>
     * <artifactId>okhttp</artifactId>
     * <version>3.13.1</version>
     * </dependency>
     */
    public static String postForm(String appCode, String url, Map<String, String> params) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder().build();
        FormBody.Builder formbuilder = new FormBody.Builder();
        Iterator<String> it = params.keySet().iterator();
        while (it.hasNext()) {
            String key = it.next();
            formbuilder.add(key, params.get(key));
        }
        FormBody body = formbuilder.build();
        Request request = new Request.Builder().url(url).addHeader("Authorization", "APPCODE " + appCode).post(body).build();
        Response response = client.newCall(request).execute();
        log.info("返回状态码" + response.code() + ",message:" + response.message());
        String result = response.body().string();
        return result;
    }

    /** 仅判断配置齐备，不调用供应商、不返回凭据。 */
    public boolean isRealNameProviderAvailable() {
        return realNameEnabled && org.apache.commons.lang3.StringUtils.isNotBlank(appCode);
    }

    private void requireProvider() {
        if (!realNameEnabled || org.apache.commons.lang3.StringUtils.isBlank(appCode)) throw new com.ruoyi.mixun.exception.CustomException("实名认证供应商暂未启用或未配置");
    }
}
