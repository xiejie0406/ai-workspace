package com.ruoyi.mixun.model;


import java.util.Date;

public class AccessToken {
    private String id;
    private String accountId;//微信公众号的微信号
    private String expiresIn;//有效时长
    private Date updateTime;//添加、更新时间
    private String accessToken;//access_token
    private String accountToken;//token

    public String getAccountToken() {
        return accountToken;
    }
    public void setAccountToken(String accountToken) {
        this.accountToken = accountToken;
    }
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }
    public String getAccountId() {
        return accountId;
    }
    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }
    public String getExpiresIn() {
        return expiresIn;
    }
    public void setExpiresIn(String expiresIn) {
        this.expiresIn = expiresIn;
    }
    public Date getUpdateTime() {
        return updateTime;
    }
    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
    public String getAccessToken() {
        return accessToken;
    }
    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
}
