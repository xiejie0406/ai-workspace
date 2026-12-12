package com.ruoyi.mixun.service.wechat;

import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.mixun.common.constant.DateTimeConstant;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.common.utils.http.HttpUtils;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.common.utils.oss.util.OssUtil;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.service.wechat.dto.WxUserInfoDTO;
import com.ruoyi.mixun.util.HttpKit;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 微信小程序一些api接口
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.service.wechat.WxLoginService")
@Slf4j
public class WxLoginService {
    @org.springframework.beans.factory.annotation.Value("${mixun.integrations.wechat-enabled:false}")
    private boolean integrationEnabled;

    private static final String MINI_PROGRAM_GET_OPENID_URL = "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret" +
            "=%s&js_code=%s&grant_type=authorization_code";
    private static final String MINI_PROGRAM_GET_ACCESS_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String MINI_PROGRAM_GET_USER_QRCODE_URL = "https://api.weixin.qq.com/wxa/getwxacodeunlimit?access_token=%s";
    private static final String MINI_PROGRAM_GET_USER_MOBILE_URL = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=%s";


    @Value("${wx.miniprogram.appid:}")
    private String wxMiniProgramAppId;
    @Value("${wx.miniprogram.secret:}")
    private String wxMiniProgramSecret;

    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private OssUtil ossUtil;
    @Autowired
    private OssProperties ossProperties;


    /**
     * 获取用户openid
     *
     * @param code
     * @return
     */
    public WxUserInfoDTO getSessionKey(String code) {
        requireIntegration();

        String url = String.format(MINI_PROGRAM_GET_OPENID_URL, wxMiniProgramAppId, wxMiniProgramSecret, code);
        try {
            String response = HttpUtils.sendGet(url);
            JSONObject json = JSON.parseObject(response);
            log.info("wxliogin getSessionKey--->{}", json);
            WxUserInfoDTO result = new WxUserInfoDTO();
            if (json.containsKey("errcode") && json.getIntValue("errcode") != 0) {
                result.setSuccess(false);
                result.setErrCode(json.getInteger("errcode"));
                result.setErrMsg(json.getString("errmsg"));
            } else {
                result.setSuccess(true);
                result.setSessionKey(json.getString("session_key"));
                result.setOpenId(json.getString("openid"));
                result.setUnionId(json.getString("unionid"));
            }
            return result;
        } catch (Exception e) {

            throw e;
        }
    }


    /**
     * 获取账号token
     * 微信那边有效期是2个小时，7200s
     *
     * @return
     */
    public String getAccessToken() {
        requireIntegration();
        //先去缓存拿
        RBucket<String> bucket = redissonClient.getBucket(RedisKeys.WEIXIN_ACCESS_TOKEN_PREFIX);
        if (bucket.isExists()) {
            return bucket.get();
        }

        String url = String.format(MINI_PROGRAM_GET_ACCESS_TOKEN_URL, wxMiniProgramAppId, wxMiniProgramSecret);
        try {
            String response = HttpUtils.sendGet(url);
            JSONObject json = JSON.parseObject(response);

            String access_token = json.getString("access_token");
            bucket.set(access_token, 7100, TimeUnit.SECONDS);
            return access_token;
        } catch (Exception e) {

            throw e;
        }
    }


    public WxUserInfoDTO getUserInfo(String code, String encryptedData, String iv) {
        requireIntegration();
        WxUserInfoDTO wxUserInfoDTO = getSessionKey(code);
        String sessionKey = wxUserInfoDTO.getSessionKey();
        WxUserInfoDTO wxUserInfoDTO1 = decodeWxUserInfo(sessionKey, encryptedData, iv);
        wxUserInfoDTO1.setSuccess(wxUserInfoDTO.getSuccess());
        wxUserInfoDTO1.setOpenId(wxUserInfoDTO.getOpenId());
        wxUserInfoDTO1.setUnionId(wxUserInfoDTO.getUnionId());
        wxUserInfoDTO1.setErrMsg(wxUserInfoDTO.getErrMsg());
        return wxUserInfoDTO1;
    }



    public WxUserInfoDTO decodeWxUserInfo(String sessionKey, String encryptedData, String iv) {
        WxUserInfoDTO wxUserInfoDTO = new WxUserInfoDTO();
        wxUserInfoDTO.setSessionKey(sessionKey);
        String json = decryptS5(encryptedData, "UTF-8", sessionKey, iv);
        log.info("微信获取用户信息 json={}", json);
        if (StringUtils.isNotBlank(json)) {
            JSONObject jsonObject = JSON.parseObject(json);
            if (Objects.nonNull(jsonObject)) {
                String phoneNumber = jsonObject.getString("phoneNumber");
                if (StringUtils.isNotBlank(phoneNumber)) {
                    wxUserInfoDTO.setPhoneNumber(phoneNumber);
                }
                String nickName = jsonObject.getString("nickName");
                if (StringUtils.isNotBlank(nickName)) {
                    wxUserInfoDTO.setNickname(nickName);
                }
                String avatarUrl = jsonObject.getString("avatarUrl");
                if (StringUtils.isNotBlank(avatarUrl)) {
                    wxUserInfoDTO.setAvatarUrl(avatarUrl);
                }
                String province = jsonObject.getString("province");
                if (StringUtils.isNotBlank(province)) {
                    wxUserInfoDTO.setProvince(province);
                }
                String city = jsonObject.getString("city");
                if (StringUtils.isNotBlank(city)) {
                    wxUserInfoDTO.setCity(city);
                }
                Integer gender = jsonObject.getInteger("gender");
                if (Objects.nonNull(gender)) {
                    wxUserInfoDTO.setGender(gender);
                }
            }
        }
        return wxUserInfoDTO;
    }

    public String getUserMobile(String code) throws Exception {
        requireIntegration();
        String accessToken = getAccessToken();
        String url = String.format(MINI_PROGRAM_GET_USER_MOBILE_URL, accessToken);
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("code", code);
            String response = HttpKit.post(url, jsonObject.toJSONString());
            JSONObject json = JSON.parseObject(response);
            log.info("微信getUserMobile--->{}", json);
            JSONObject phoneNumber = json.getJSONObject("phone_info");
            return phoneNumber.getString("phoneNumber");
        } catch (Exception e) {

            throw e;
        }
    }

    /**
     * 解密工具直接放进去即可
     */
    public static String decryptS5(String sSrc, String encodingFormat, String sKey, String ivParameter) {
        try {
            byte[] encrypData = Base64Decoder.decode(sSrc);
            byte[] raw = Base64Decoder.decode(sKey);
            byte[] ivData = Base64Decoder.decode(ivParameter);

            SecretKeySpec keySpec = new SecretKeySpec(raw, "AES");
            IvParameterSpec iv = new IvParameterSpec(ivData);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, keySpec, iv);

            byte[] original = cipher.doFinal(encrypData);
            return new String(original, encodingFormat);
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

// 生成二维码
    public String getUserQrcode(Long uid) {
        requireIntegration();
        String accessToken = getAccessToken();
        RestTemplate rest = new RestTemplate();
        String url = String.format(MINI_PROGRAM_GET_USER_QRCODE_URL, accessToken);
//        存的数据
        Map<String, Object> param = new HashMap<>();
        param.put("scene", uid);
        param.put("page", "pages/tabber/index/index");
        param.put("width", 430);
        param.put("auto_color", false);
        Map<String, Object> line_color = new HashMap<>();
        line_color.put("r", 0);
        line_color.put("g", 0);
        line_color.put("b", 0);
        param.put("line_color", line_color);
        MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();
        HttpEntity requestEntity = new HttpEntity(param, headers);
        ResponseEntity<byte[]> entity = rest.exchange(url, HttpMethod.POST, requestEntity, byte[].class,
                new Object[0]);
        byte[] result = entity.getBody();
        String filename = DigestUtils.md5Hex(System.currentTimeMillis() + "") + ".png";
        String imgUrl;
        try {
            //文件目录以年月日
            String dayDir = DateUtil.format(new Date(), DateTimeConstant.DAY_PATTERN) + "/";
            imgUrl = ossProperties.getImgDomain() + ossUtil.putObjectWithInputStream(ossProperties.getImgBucketName(), dayDir,
                    new ByteArrayInputStream(result), filename);
        } catch (IOException e) {
            log.error("二维码生成失败", e);
            throw new CustomException("二维码生成失败，请联系平台客服人员");
        }

        return imgUrl;
    }


//    public static WxUserInfoDTO getUserInfo(WxLoginRequest wxLoginInfo, String sessionKey) {
//        String signStr = wxLoginInfo.getRawData() + sessionKey;
//        String mySignature = DigestUtils.sha1Hex(signStr);
//        if(!mySignature.equals(wxLoginInfo.getSignature())){
//            log.error("微信登录验签失败： SHA1 签名串={},mySignature={} ,yourSignature={}",signStr, mySignature,wxLoginInfo.getSignature());
//            throw new WxUserApiException("微信登录校验失败");
//        }
//        WxUserInfoDTO wxUserInfoDTO = WxUserInfoDTO.builder()
//                .success(false)
//                .build();
//
//        // 被加密的数据
//        byte[] dataByte = Base64.decode(wxLoginInfo.getEncryptedData());
//        // 加密秘钥
//        byte[] keyByte = Base64.decode(sessionKey);
//        // 偏移量
//        byte[] ivByte = Base64.decode(wxLoginInfo.getIv());
//        try {
//            // 如果密钥不足16位，那么就补足. 这个if 中的内容很重要
//            int base = 16;
//            if (keyByte.length % base != 0) {
//                int groups = keyByte.length / base + (keyByte.length % base != 0 ? 1 : 0);
//                byte[] temp = new byte[groups * base];
//                Arrays.fill(temp, (byte) 0);
//                System.arraycopy(keyByte, 0, temp, 0, keyByte.length);
//                keyByte = temp;
//            }
//            AES aes = new AES();
//            // 初始化
//            Security.addProvider(new BouncyCastleProvider());
//            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS7Padding", "BC");
//            SecretKeySpec spec = new SecretKeySpec(keyByte, "AES");
//            AlgorithmParameters parameters = AlgorithmParameters.getInstance("AES");
//            parameters.init(new IvParameterSpec(ivByte));
//            // 初始化
//            cipher.init(Cipher.DECRYPT_MODE, spec, parameters);
//            byte[] resultByte = cipher.doFinal(dataByte);
//            if (null != resultByte && resultByte.length > 0) {
//                String result = new String(resultByte, "UTF-8");
//                JSONObject obj = JSONObject.parseObject(result);
//                wxUserInfoDTO.setSuccess(true);
//                wxUserInfoDTO.setNickname(obj.getString("nickName"));
//                wxUserInfoDTO.setAvatar(obj.getString("avatarUrl"));
//            }
//        } catch (Exception e) {
//            wxUserInfoDTO.setSuccess(false);
//            log.error("微信登录解析用户信息异常:",e);
//        }
//        return wxUserInfoDTO;
//    }

    private void requireIntegration() {
        if (!integrationEnabled || org.apache.commons.lang3.StringUtils.isBlank(wxMiniProgramAppId) || org.apache.commons.lang3.StringUtils.isBlank(wxMiniProgramSecret)) throw new com.ruoyi.mixun.exception.CustomException("微信能力暂未启用或未配置");
    }
}
