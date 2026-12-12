package com.ruoyi.mixun.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonParam implements Serializable {

    private static final long serialVersionUID = 4076115838525532743L;
    //默认小程序appid，兼容旧版（旧版公参里没有该参数)
    private static final String defaultMiniAppId = "wx0b777d24886ad854";
    //推广跟踪ID(前端带在公参)
    private String linkId;
    //小程序appid
    private String miniAppId;

    //（兼容旧版，新版带在特定接口参数不放在公参，服务端特定接口会接收该参数并设置到公参里）
    private String clickid;
    //公众号ID（兼容旧版，新版该参数放在播放详情接口参数）
    private String mpAppid;
    //是否关注公众号（兼容旧版，新版不需要该参数，由前端自己保留作判断）
    private Boolean followMp;
    //从第几集开始关注公众号（兼容旧版，新版不需要该参数，由前端自己保留作判断）
    private Integer followEpisodeNo;

    //服务端自己设置到公参
    private String ip;
    //服务端自己设置到公参
    private Long shareUid;
    private String userAgent;
    //小程序类型 1微信小程序 2抖音小程序 3微信h5 4App 5快应用
    private Integer platType;
    //版本号
    private String ver;
    private String deviceId;
    //设备类型1-Android  2-IOS
    private String deviceType;
    private Long deptId;

    private String androidId;
    //渠道code
    private String ch;
    private String imei;
    private String oaid;
    private String mac;
    //手机品牌
    private String brand;
    //手机型号
    private String model;
    //操作系统 1-Android  2-IOS
    private Integer os;
    //APP包名
    private String pkg;
    //设备唯一码
    private String smid;

}
