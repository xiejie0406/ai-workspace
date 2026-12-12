package com.ruoyi.mixun.util.yidun.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@com.ruoyi.mixun.integration.MixunEnabled

@Configuration
//@PropertySource("classpath:yidun.properties")
@ConfigurationProperties(prefix = "yd")
public class YDProperties {
    /**
     * 产品密钥ID，产品标识
     */
    private String secretId;
    /**
     * 产品私有密钥，服务端生成签名信息使用，请严格保管，避免泄露
     */
    private String secretKey;
    /**
     * 业务ID，易盾根据产品业务特点分配男用户昵称
     */
    private String businessIdManNickname;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdManHeadimg;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdManAlbum;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdManSignature;
    /**
     * 业务ID，易盾根据产品业务特点分配男用户昵称
     */
    private String businessIdFemaleNickname;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdFemaleHeadimg;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdFemaleAlbum;
    /**
     * 业务ID，易盾根据产品业务特点分配
     */
    private String businessIdFemaleSignature;
    /**
     * 业务ID，易盾实证认证
     */
    private String businessIdIdCardAuth;
    /**
     * 业务ID，防作弊
     */
    private String businessIdCommonCheck;

    /**
     * 易盾反垃圾云服务文本在线检测接口地址
     */
    private String apiUrlText;
    /**
     * 易盾反垃圾云服务图片在线检测接口地址
     */
    private String apiUrlImage;
    /**
     * 易盾实证认证在线检测接口地址
     */
    private String apiUrlIdCardCheck;
    /**
     * 易盾防作弊在线检测接口地址
     */
    private String apiUrlCommonCheck;


    /**
     * 文本检测接口版本号
     */
    private String textCheckApiVersion;
    /**
     * 图片检测接口版本号
     */
    private String imageCheckApiVersion;
    /**
     * 实证认证接口版本号
     */
    private String idCardCheckApiVersion;
    /**
     * 防作弊接口版本号
     */
    private String commonCheckApiVersion;

    /**
     * 用户标识
     */
    private String userAccount;

    public String getSecretId() {
        return secretId;
    }

    public void setSecretId(String secretId) {
        this.secretId = secretId;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBusinessIdManNickname() {
        return businessIdManNickname;
    }

    public void setBusinessIdManNickname(String businessIdManNickname) {
        this.businessIdManNickname = businessIdManNickname;
    }

    public String getBusinessIdManHeadimg() {
        return businessIdManHeadimg;
    }

    public void setBusinessIdManHeadimg(String businessIdManHeadimg) {
        this.businessIdManHeadimg = businessIdManHeadimg;
    }

    public String getBusinessIdManAlbum() {
        return businessIdManAlbum;
    }

    public void setBusinessIdManAlbum(String businessIdManAlbum) {
        this.businessIdManAlbum = businessIdManAlbum;
    }

    public String getBusinessIdManSignature() {
        return businessIdManSignature;
    }

    public void setBusinessIdManSignature(String businessIdManSignature) {
        this.businessIdManSignature = businessIdManSignature;
    }

    public String getBusinessIdFemaleNickname() {
        return businessIdFemaleNickname;
    }

    public void setBusinessIdFemaleNickname(String businessIdFemaleNickname) {
        this.businessIdFemaleNickname = businessIdFemaleNickname;
    }

    public String getBusinessIdFemaleHeadimg() {
        return businessIdFemaleHeadimg;
    }

    public void setBusinessIdFemaleHeadimg(String businessIdFemaleHeadimg) {
        this.businessIdFemaleHeadimg = businessIdFemaleHeadimg;
    }

    public String getBusinessIdFemaleAlbum() {
        return businessIdFemaleAlbum;
    }

    public void setBusinessIdFemaleAlbum(String businessIdFemaleAlbum) {
        this.businessIdFemaleAlbum = businessIdFemaleAlbum;
    }

    public String getBusinessIdFemaleSignature() {
        return businessIdFemaleSignature;
    }

    public void setBusinessIdFemaleSignature(String businessIdFemaleSignature) {
        this.businessIdFemaleSignature = businessIdFemaleSignature;
    }

    public String getBusinessIdIdCardAuth() {
        return businessIdIdCardAuth;
    }

    public void setBusinessIdIdCardAuth(String businessIdIdCardAuth) {
        this.businessIdIdCardAuth = businessIdIdCardAuth;
    }

    public String getApiUrlText() {
        return apiUrlText;
    }

    public void setApiUrlText(String apiUrlText) {
        this.apiUrlText = apiUrlText;
    }

    public String getApiUrlImage() {
        return apiUrlImage;
    }

    public void setApiUrlImage(String apiUrlImage) {
        this.apiUrlImage = apiUrlImage;
    }

    public String getApiUrlIdCardCheck() {
        return apiUrlIdCardCheck;
    }

    public void setApiUrlIdCardCheck(String apiUrlIdCardCheck) {
        this.apiUrlIdCardCheck = apiUrlIdCardCheck;
    }

    public String getUserAccount() {
        return userAccount;
    }

    public void setUserAccount(String userAccount) {
        this.userAccount = userAccount;
    }

    public String getTextCheckApiVersion() {
        return textCheckApiVersion;
    }

    public void setTextCheckApiVersion(String textCheckApiVersion) {
        this.textCheckApiVersion = textCheckApiVersion;
    }

    public String getImageCheckApiVersion() {
        return imageCheckApiVersion;
    }

    public void setImageCheckApiVersion(String imageCheckApiVersion) {
        this.imageCheckApiVersion = imageCheckApiVersion;
    }

    public String getIdCardCheckApiVersion() {
        return idCardCheckApiVersion;
    }

    public void setIdCardCheckApiVersion(String idCardCheckApiVersion) {
        this.idCardCheckApiVersion = idCardCheckApiVersion;
    }

    public String getBusinessIdCommonCheck() {
        return businessIdCommonCheck;
    }

    public void setBusinessIdCommonCheck(String businessIdCommonCheck) {
        this.businessIdCommonCheck = businessIdCommonCheck;
    }

    public String getApiUrlCommonCheck() {
        return apiUrlCommonCheck;
    }

    public void setApiUrlCommonCheck(String apiUrlCommonCheck) {
        this.apiUrlCommonCheck = apiUrlCommonCheck;
    }

    public String getCommonCheckApiVersion() {
        return commonCheckApiVersion;
    }

    public void setCommonCheckApiVersion(String commonCheckApiVersion) {
        this.commonCheckApiVersion = commonCheckApiVersion;
    }
}
