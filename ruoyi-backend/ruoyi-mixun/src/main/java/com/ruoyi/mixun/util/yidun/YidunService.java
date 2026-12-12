package com.ruoyi.mixun.util.yidun;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ruoyi.mixun.util.crypto.MD5Util;
import com.ruoyi.mixun.util.yidun.config.YDProperties;
import com.ruoyi.mixun.util.yidun.result.commoncheck.YDCommonCheckResult;
import com.ruoyi.mixun.util.yidun.result.idcard.ReasonTypes;
import com.ruoyi.mixun.util.yidun.result.idcard.Result;
import com.ruoyi.mixun.util.yidun.result.idcard.YDIdCardCheckResult;
import com.ruoyi.mixun.util.yidun.result.image.YDImageResult;
import com.ruoyi.mixun.util.yidun.result.text.YDTextResult;
import com.ruoyi.mixun.util.yidun.util.SignatureUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.util.yidun.YidunService")
@Slf4j
public class YidunService {

    @Autowired
    private YDProperties ydProperties;

    private static Logger yidunCommonCheckLogger = LoggerFactory.getLogger("yidunCommonCheck");

    /**
     * 易盾头像在线鉴定
     */
    public YDImageResult headimgCheck(Long uid, boolean male, String... imageUrl) {
        if (log.isInfoEnabled()) {
            log.info("易盾图片审核 headimgCheck ==> uid:{}, imageUrl:{}", uid, imageUrl);
        }
        // 1.设置公共参数
        Map<String, String> params = createParam(male ? ydProperties.getBusinessIdManHeadimg() : ydProperties.getBusinessIdFemaleHeadimg(),
                ydProperties.getImageCheckApiVersion());

        // 2.设置私有参数
        putImage(params, imageUrl);

        return imageCheck(uid, params);
    }

    public YDImageResult photoCheck(Long uid, boolean male, String... imageUrl) {
        if (log.isInfoEnabled()) {
            log.info("易盾图片审核 photoCheck ==> uid:{}, imageUrl:{}", uid, imageUrl);
        }
        // 1.设置公共参数
        Map<String, String> params = createParam(male ? ydProperties.getBusinessIdManAlbum() : ydProperties.getBusinessIdFemaleAlbum(),
                ydProperties.getImageCheckApiVersion());

        // 2.设置私有参数
        putImage(params, imageUrl);

        return imageCheck(uid, params);
    }

    /**
     * 易盾昵称在线鉴定
     */
    public YDTextResult nicknameCheck(Long uid, boolean male, String content) {
        if (log.isInfoEnabled()) {
            log.info("易盾文本审核 nicknameCheck ==> uid:{}, content:{}", uid, content);
        }
        // 1.设置公共参数
        Map<String, String> params = createParam(male ? ydProperties.getBusinessIdManNickname() : ydProperties.getBusinessIdFemaleNickname(),
                ydProperties.getTextCheckApiVersion());

        // 2.设置私有参数
        params.put("content", content);

        return textCheck(uid, params);
    }

    /**
     * 易盾签名在线鉴定
     */
    public YDTextResult signCheck(Long uid, boolean male, String content) {
        if (log.isInfoEnabled()) {
            log.info("易盾文本审核 signCheck ==> uid:{}, content:{}", uid, content);
        }
        // 1.设置公共参数
        Map<String, String> params = createParam(male ? ydProperties.getBusinessIdManSignature() : ydProperties.getBusinessIdFemaleSignature(),
                ydProperties.getTextCheckApiVersion());

        // 2.设置私有参数
        params.put("content", content);

        return textCheck(uid, params);
    }


    /**
     * 易盾实证认证接口
     *
     * @param uid             用户uid
     * @param name            姓名
     * @param cardNo          身份证号
     * @param frontPicture    身份证正面照片
     * @param backPicture     身份证背面照片
     * @param handHoldPicture 手持身份证照片
     */
    public YDIdCardCheckResult idCardCheck(String uid, String name, String cardNo, String frontPicture,
                                           String backPicture,
                                           String handHoldPicture) {
        if (log.isInfoEnabled()) {
            log.info("易盾实证认证 ==> uid:{}, name:{}, cardNo:{}, frontPicture:{}, backPicture:{}, handHoldPicture:{}",
                    uid, name, cardNo, frontPicture, backPicture, handHoldPicture);
        }
        // 1.设置公共参数
        Map<String, String> params = createParam(ydProperties.getBusinessIdIdCardAuth(),
                ydProperties.getIdCardCheckApiVersion());
        // 2.设置私有参数
        params.put("name", name);
        params.put("cardNo", cardNo);

        boolean hasPic = false;
        if (StringUtils.isNotEmpty(frontPicture)) {
            params.put("frontPicture", frontPicture);
            hasPic = true;
        }
        if (StringUtils.isNotEmpty(backPicture)) {
            params.put("backPicture", backPicture);
            hasPic = true;
        }
        if (StringUtils.isNotEmpty(handHoldPicture)) {
            params.put("handHoldPicture", handHoldPicture);
            hasPic = true;
        }
        if (hasPic) {
            params.put("picType", "1");
        }

        // 3.生成签名信息
        String signature = SignatureUtils.genSignature(ydProperties.getSecretKey(), params);
        params.put("signature", signature);
        // 4.发送HTTP请求
        String response = null;
//        try {
//            response = HttpUtils.httpPostForm(ydProperties.getApiUrlIdCardCheck(), params);
//            if (log.isInfoEnabled()) {
//                log.info("name:{}, idCardNo:{} | 易盾实证认证结果 <== {}", name, cardNo, response);
//            }
//        } catch (IOException e) {
//            log.error("调用易盾实证认证接口出现异常", e);
//            throw new RuntimeException("调用实证认证接口出现异常:"+e.getMessage());
//        }
        // 5.解析接口返回值
        Validate.notEmpty(response, "调用易盾实证认证接口出错，返回为空");
        YDIdCardCheckResult checkResult = JSONObject.parseObject(response, YDIdCardCheckResult.class);
        Validate.isTrue(checkResult.getCode() == 200, checkResult.getMsg());
        Result result = checkResult.getResult();
        if (result.getStatus() == 1) {
            log.info(String.format("name=%s，idCardNo=%s，taskId=%s，在线认证结果：通过", name, cardNo, result.getTaskId()));
        } else if (result.getStatus() == 2) {
            log.info(String.format("name=%s，idCardNo=%s，taskId=%s，在线认证结果：不通过, 原因：%s - %s", name, cardNo,
                    result.getTaskId(), result.getReasonType(), ReasonTypes.getReason(result.getReasonType())));
        } else if (result.getStatus() == 0) {
            log.info(String.format("name=%s，idCardNo=%s，taskId=%s，在线认证结果：待定", name, cardNo, result.getTaskId()));
        }
        return checkResult;
    }

    /**
     * 易盾防作弊检测接口
     *
     * @param token  客户端上传的token
     * @param uid    用户uid
     * @param mobile 用户手机号
     * @param ip     用户ip地址
     * @return
     */
    public YDCommonCheckResult commonCheck(String token, Long uid, String mobile, String ip) {
        yidunCommonCheckLogger.info("易盾防作弊检测 ==> token:{}, uid:{}, mobile:{}, ip:{}", token, uid, mobile, ip);

        // 1.设置公共参数
        Map<String, String> params = createPublicParamCommonCheck(ydProperties.getBusinessIdCommonCheck(),
                ydProperties.getCommonCheckApiVersion());
        // 2.设置私有参数
        params.put("token", token);
        params.put("account", uid.toString());
        if (StringUtils.isNotBlank(mobile)) {
            params.put("phone", MD5Util.digest(mobile));
        }
        params.put("ip", ip);
        params.put("activityId", "entry");
        // 3.生成签名信息
        String signature = SignatureUtils.genSignature(ydProperties.getSecretKey(), params);
        params.put("signature", signature);
        // 4.发送HTTP请求
        String response = null;
//        try {
//            response = HttpUtils.httpPostForm(ydProperties.getApiUrlCommonCheck(), params);
//            yidunCommonCheckLogger.info("易盾防作弊检测结果 token:{}, uid:{}, mobile:{}, ip:{} | {}", token, uid, mobile,
//                    ip, response);
//        } catch (IOException e) {
//            yidunCommonCheckLogger.error("调用易盾防作弊检测接口出现异常", e);
//            throw new RuntimeException("调用易盾防作弊检测接口出现异常:"+e.getMessage());
//        }
        Validate.notEmpty(response, "调用易盾防作弊检测接口出错，返回为空");
        YDCommonCheckResult result = JSONObject.parseObject(response, YDCommonCheckResult.class);
        Validate.isTrue(result.getCode() == 200, result.getMsg());

        return result;
    }




    private Map<String, String> createParam(String bussId, String apiVersion) {
        Map<String, String> params = new HashMap<>();
        params.put("secretId", ydProperties.getSecretId());
        params.put("businessId", bussId);
        params.put("version", apiVersion);
        params.put("timestamp", String.valueOf(System.currentTimeMillis()));
        params.put("nonce", String.valueOf(new Random().nextInt()));
        return params;
    }

    private Map<String, String> createPublicParamCommonCheck(String bussId, String apiVersion) {
        Map<String, String> params = new HashMap<>();
        params.put("secretId", ydProperties.getSecretId());
        params.put("businessId", bussId);
        params.put("version", apiVersion);
        params.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        params.put("nonce", String.valueOf(new Random().nextInt()));
        return params;
    }


    /**
     * 易盾图片在线鉴定
     */
    private YDImageResult imageCheck(Long uid, Map<String, String> params) {
        params.put("account", ydProperties.getUserAccount() + "_" + uid);
        // 3.生成签名信息
        String signature = SignatureUtils.genSignature(ydProperties.getSecretKey(), params);
        params.put("signature", signature);
        // 4.发送HTTP请求
        String response = null;
//        try {
//            response = HttpUtils.httpPostForm(ydProperties.getApiUrlImage(), params);
//            if (log.isInfoEnabled()) {
//                log.info("易盾图片审核结果 <== {}", response);
//            }
//        } catch (IOException e) {
//            log.error("调用易盾图片检测接口出现异常", e);
//            throw new RuntimeException("调用易盾图片检测接口出现异常");
//        }
        // 5.解析接口返回值
        Validate.notEmpty(response, "调用易盾图片检测接口出错，返回为空");
        YDImageResult result = JSONObject.parseObject(response, YDImageResult.class);
        Validate.isTrue(result.getCode() == 200, result.getMsg());
        return result;
    }


    private Map<String, String> putImage(Map<String, String> params, String... imageUrls){
        // 一次可传多张.
        JSONArray jsonArray = new JSONArray();
        // 传图片URL type:1 url , type:2 base64
        for (String imgUrl : imageUrls) {
            JSONObject image = new JSONObject();
            image.put("name", imgUrl);
            image.put("type", 1);
            image.put("data", imgUrl);
            jsonArray.add(image);
        }
        params.put("images", jsonArray.toString());
        return params;
    }

    private YDTextResult textCheck(Long uid, Map<String, String> params){
        String dataId = String.valueOf(System.currentTimeMillis());
        params.put("dataId", dataId);
        params.put("account", ydProperties.getUserAccount() + "_" + uid);
        params.put("publishTime", String.valueOf(System.currentTimeMillis()));
        // 3.生成签名信息
        String signature = SignatureUtils.genSignature(ydProperties.getSecretKey(), params);
        params.put("signature", signature);
        // 4.发送HTTP请求
        String response = null;
//        try {
//            response = HttpUtils.httpPostForm(ydProperties.getApiUrlText(), params);
//            if (log.isInfoEnabled()) {
//                log.info("易盾文本审核结果 uid:{}, dataId:{}, content:{} <== {}", uid, dataId, JSON.toJSONString(params), response);
//            }
//        } catch (IOException e) {
//            log.error("调用易盾文本检测接口出现异常", e);
//            throw new RuntimeException("调用易盾文本检测接口出现异常");
//        }
        Validate.notEmpty(response, "调用易盾文本检测接口出错，返回为空");
        YDTextResult result = JSONObject.parseObject(response, YDTextResult.class);
        Validate.isTrue(result.getCode() == 200, result.getMsg());
        return result;
    }


}
