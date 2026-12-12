package com.ruoyi.mixun.model;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import io.swagger.annotations.ApiModel;
import lombok.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;

/**
 * 事件埋点数据对象 w_event_track_log
 *
 * @author ruoyi
 * @date 2023-08-06
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_event_track_log")
@ApiModel(value = "EventTrackLog对象", description = "事件埋点数据")
public class EventTrackLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 事件类型 */
    @Excel(name = "事件类型")
    private String eventType;

    /** 事件名称 */
    @Excel(name = "事件名称")
    private String eventName;

    /** 事件页面入口 */
    @Excel(name = "事件页面入口")
    private String pageFrom;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** appid */
    @Excel(name = "appid")
    private String appId;

    /** 小程序类型 */
    @Excel(name = "小程序类型")
    private Integer platType;

    /** 渠道code */
    @Excel(name = "渠道code")
    private String ch;

    /** 应用版本号 */
    @Excel(name = "应用版本号")
    private String ver;

    /** 设备类型 */
    @Excel(name = "设备类型")
    private Integer deviceType;

    /** 设备id */
    @Excel(name = "设备id")
    private String deviceId;

    /** 安卓id */
    @Excel(name = "安卓id")
    private String androidId;

    /** imei */
    @Excel(name = "imei")
    private String imei;

    /** oaid */
    @Excel(name = "oaid")
    private String oaid;

    /** mac */
    @Excel(name = "mac")
    private String mac;

    /** 手机品牌 */
    @Excel(name = "手机品牌")
    private String brand;

    /** 手机型号 */
    @Excel(name = "手机型号")
    private String model;

    /** 应用包名 */
    @Excel(name = "应用包名")
    private String pkg;

    /** smid */
    @Excel(name = "smid")
    private String smid;

    /** ip */
    @Excel(name = "ip")
    private String ip;

    /** 时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date time;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setEventType(String eventType)
    {
        this.eventType = eventType;
    }

    public String getEventType()
    {
        return eventType;
    }
    public void setEventName(String eventName)
    {
        this.eventName = eventName;
    }

    public String getEventName()
    {
        return eventName;
    }
    public void setPageFrom(String pageFrom)
    {
        this.pageFrom = pageFrom;
    }

    public String getPageFrom()
    {
        return pageFrom;
    }
    public void setUid(Long uid)
    {
        this.uid = uid;
    }

    public Long getUid()
    {
        return uid;
    }
    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getAppId()
    {
        return appId;
    }
    public void setPlatType(Integer platType)
    {
        this.platType = platType;
    }

    public Integer getPlatType()
    {
        return platType;
    }
    public void setCh(String ch)
    {
        this.ch = ch;
    }

    public String getCh()
    {
        return ch;
    }
    public void setVer(String ver)
    {
        this.ver = ver;
    }

    public String getVer()
    {
        return ver;
    }
    public void setDeviceType(Integer deviceType)
    {
        this.deviceType = deviceType;
    }

    public Integer getDeviceType()
    {
        return deviceType;
    }
    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getDeviceId()
    {
        return deviceId;
    }
    public void setAndroidId(String androidId)
    {
        this.androidId = androidId;
    }

    public String getAndroidId()
    {
        return androidId;
    }
    public void setImei(String imei)
    {
        this.imei = imei;
    }

    public String getImei()
    {
        return imei;
    }
    public void setOaid(String oaid)
    {
        this.oaid = oaid;
    }

    public String getOaid()
    {
        return oaid;
    }
    public void setMac(String mac)
    {
        this.mac = mac;
    }

    public String getMac()
    {
        return mac;
    }
    public void setBrand(String brand)
    {
        this.brand = brand;
    }

    public String getBrand()
    {
        return brand;
    }
    public void setModel(String model)
    {
        this.model = model;
    }

    public String getModel()
    {
        return model;
    }
    public void setPkg(String pkg)
    {
        this.pkg = pkg;
    }

    public String getPkg()
    {
        return pkg;
    }
    public void setSmid(String smid)
    {
        this.smid = smid;
    }

    public String getSmid()
    {
        return smid;
    }
    public void setIp(String ip)
    {
        this.ip = ip;
    }

    public String getIp()
    {
        return ip;
    }
    public void setTime(Date time)
    {
        this.time = time;
    }

    public Date getTime()
    {
        return time;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("eventType", getEventType())
            .append("eventName", getEventName())
            .append("pageFrom", getPageFrom())
            .append("uid", getUid())
            .append("appId", getAppId())
            .append("platType", getPlatType())
            .append("ch", getCh())
            .append("ver", getVer())
            .append("deviceType", getDeviceType())
            .append("deviceId", getDeviceId())
            .append("androidId", getAndroidId())
            .append("imei", getImei())
            .append("oaid", getOaid())
            .append("mac", getMac())
            .append("brand", getBrand())
            .append("model", getModel())
            .append("pkg", getPkg())
            .append("smid", getSmid())
            .append("ip", getIp())
            .append("time", getTime())
            .toString();
    }
}
