package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * APP渠道包升级配置对象 m_app_update_file
 *
 * @author meiguang
 * @date 2021-08-04
 */
@TableName(value = "w_app_update_file", autoResultMap = true)
public class AppUpdateFile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** APP */
    @Excel(name = "APP")
    private Integer appId;

    /** 版本号 */
    @Excel(name = "版本号")
    private Integer versionCode;

    /** 渠道 */
    @Excel(name = "渠道")
    private String ch;

    /** 下载URL */
    @Excel(name = "下载URL")
    private String downloadUrl;

    /** 是否可用 */
    @Excel(name = "是否可用")
    private Integer enabled;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setAppId(Integer appId)
    {
        this.appId = appId;
    }

    public Integer getAppId()
    {
        return appId;
    }
    public void setVersionCode(Integer versionCode)
    {
        this.versionCode = versionCode;
    }

    public Integer getVersionCode()
    {
        return versionCode;
    }
    public void setCh(String ch)
    {
        this.ch = ch;
    }

    public String getCh()
    {
        return ch;
    }
    public void setDownloadUrl(String downloadUrl)
    {
        this.downloadUrl = downloadUrl;
    }

    public String getDownloadUrl()
    {
        return downloadUrl;
    }
    public void setEnabled(Integer enabled)
    {
        this.enabled = enabled;
    }

    public Integer getEnabled()
    {
        return enabled;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("appId", getAppId())
            .append("versionCode", getVersionCode())
            .append("ch", getCh())
            .append("downloadUrl", getDownloadUrl())
            .append("enabled", getEnabled())
            .toString();
    }
}
