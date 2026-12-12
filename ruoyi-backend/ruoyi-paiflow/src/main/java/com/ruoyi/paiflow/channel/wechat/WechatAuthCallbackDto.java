package com.ruoyi.paiflow.channel.wechat;

/** 原微信回调字段显式实现，保持原builder协议；不生成包含私密授权码的toString。 */
public class WechatAuthCallbackDto {
    private String appId;
    private String infoType;
    private String authorizerAppid;
    private String authorizationCode;
    private String authorizationCodeExpiredTime;
    private String preAuthCode;
    private String createTime;
    private String componentVerifyTicket;
    public WechatAuthCallbackDto() {}
    public String getAppId(){return appId;} public void setAppId(String value){this.appId=value;}
    public String getInfoType(){return infoType;} public void setInfoType(String value){this.infoType=value;}
    public String getAuthorizerAppid(){return authorizerAppid;} public void setAuthorizerAppid(String value){this.authorizerAppid=value;}
    public String getAuthorizationCode(){return authorizationCode;} public void setAuthorizationCode(String value){this.authorizationCode=value;}
    public String getAuthorizationCodeExpiredTime(){return authorizationCodeExpiredTime;} public void setAuthorizationCodeExpiredTime(String value){this.authorizationCodeExpiredTime=value;}
    public String getPreAuthCode(){return preAuthCode;} public void setPreAuthCode(String value){this.preAuthCode=value;}
    public String getCreateTime(){return createTime;} public void setCreateTime(String value){this.createTime=value;}
    public String getComponentVerifyTicket(){return componentVerifyTicket;} public void setComponentVerifyTicket(String value){this.componentVerifyTicket=value;}
    public static Builder builder(){return new Builder();}
    public static class Builder {
        private final WechatAuthCallbackDto value=new WechatAuthCallbackDto();
        public Builder appId(String next){value.appId=next;return this;}
        public Builder infoType(String next){value.infoType=next;return this;}
        public Builder authorizerAppid(String next){value.authorizerAppid=next;return this;}
        public Builder authorizationCode(String next){value.authorizationCode=next;return this;}
        public Builder authorizationCodeExpiredTime(String next){value.authorizationCodeExpiredTime=next;return this;}
        public Builder preAuthCode(String next){value.preAuthCode=next;return this;}
        public Builder createTime(String next){value.createTime=next;return this;}
        public Builder componentVerifyTicket(String next){value.componentVerifyTicket=next;return this;}
        public WechatAuthCallbackDto build(){return value;}
    }
}
