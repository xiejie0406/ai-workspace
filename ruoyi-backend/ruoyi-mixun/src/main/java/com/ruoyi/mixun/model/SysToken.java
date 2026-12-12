package com.ruoyi.mixun.model;

import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 小程序信息对象 sys_token
 *
 * @author ruoyi
 * @date 2022-11-28
 */
public class SysToken extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 编号 */
    private Long id;

    /** 访问令牌 */
    @Excel(name = "访问令牌")
    private String accessToken;

    /** 有效时长 */
    @Excel(name = "有效时长")
    private String expiresIn;

    /** 小程序id */
    @Excel(name = "小程序id")
    private String appid;

    /** 小程序秘钥 */
    @Excel(name = "小程序秘钥")
    private String appsecret;

    /** 页 */
    @Excel(name = "页")
    private String page;

    /** 微信公众号的微信号 */
    @Excel(name = "微信公众号的微信号")
    private String accountId;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setAccessToken(String accessToken)
    {
        this.accessToken = accessToken;
    }

    public String getAccessToken()
    {
        return accessToken;
    }
    public void setExpiresIn(String expiresIn)
    {
        this.expiresIn = expiresIn;
    }

    public String getExpiresIn()
    {
        return expiresIn;
    }
    public void setAppid(String appid)
    {
        this.appid = appid;
    }

    public String getAppid()
    {
        return appid;
    }
    public void setAppsecret(String appsecret)
    {
        this.appsecret = appsecret;
    }

    public String getAppsecret()
    {
        return appsecret;
    }
    public void setPage(String page)
    {
        this.page = page;
    }

    public String getPage()
    {
        return page;
    }
    public void setAccountId(String accountId)
    {
        this.accountId = accountId;
    }

    public String getAccountId()
    {
        return accountId;
    }

}
