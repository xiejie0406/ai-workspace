package com.ruoyi.mixun.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * app应用相关信息（包名、微信配置、支付配置、所有相关配置）对象 m_app_info
 *
 * @author ruoyi
 * @date 2021-08-04
 */
@Data
@NoArgsConstructor
@ToString
public class AppInfoDTO {
    private Long id;
    @ApiModelProperty(value = "应用包名" )
    private String pkg;
    @ApiModelProperty(value = "应用名称" )
    private String pkgName;
    @ApiModelProperty(value = "微信APPID" )
    private String wxAppId;
    @ApiModelProperty(value = "微信secret" )
    private String wxAppSecret;
    @ApiModelProperty(value = "微信参数" )
    private String wxPayParam;
    @ApiModelProperty(value = "极光key" )
    private String jiguangKey;
    @ApiModelProperty(value = "极光secret" )
    private String jiguangSecret;
    @ApiModelProperty(value = "开启折首充活动" )
    private Integer activityRechargeEnabled;
    @ApiModelProperty(value = "折扣充值商品id" )
    private String activityRechargeProductId;
    @ApiModelProperty(value = "一折充值商品的折扣配置" )
    private Integer activityRechargeDiscount;
    @ApiModelProperty(value = "开启每日签到" )
    private Integer dailySignEnabled;
    @ApiModelProperty(value = "开启每日任务" )
    private Integer dailyTaskEnabled;
    @ApiModelProperty(value = "充值钻石数" )
    private Integer initRechargeDiamondAmount;
    @ApiModelProperty(value = "免费钻石数" )
    private Integer initFreeDiamondAmount;
    private Date createTime;
    private Date updateTime;
    @ApiModelProperty(value = "折扣活动序号" )
    private Integer discountSeqNo;
    @ApiModelProperty(value = "微信支付配置信息id" )
    private Integer wxPayInfoId;
    @ApiModelProperty(value = "初始赠送视频卡数量" )
    private Integer initUserVcardNum;
    @ApiModelProperty(value = "通话浮窗自动接通" )
    private Integer autoAnswerEnabled;
    @ApiModelProperty(value = "UI模板" )
    private Integer uiTemplate;
    @ApiModelProperty(value = "开放畅聊卡开通" )
    private Integer chatFreelyCardEnabled;

}
