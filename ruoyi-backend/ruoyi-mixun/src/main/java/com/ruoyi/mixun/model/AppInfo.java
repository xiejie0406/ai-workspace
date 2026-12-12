package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.common.compatmodel.SuperEntityWithOperator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * app应用相关信息（包名、微信配置、支付配置、所有相关配置）对象 m_app_info
 *
 * @author ruoyi
 * @date 2021-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@Accessors(chain = true)
@TableName(value = "m_app_info", autoResultMap = true)
public class AppInfo extends SuperEntityWithOperator {

    private static final long serialVersionUID = 1L;

    /**
     * 应用包名
     */
    @Excel(name = "应用包名")
    private String pkg;
    /**
     * 应用名称
     */
    @Excel(name = "应用名称")
    private String pkgName;
    /**
     * 微信APPID
     */
    @Excel(name = "微信APPID")
    private String wxAppId;
    /**
     * 微信secret
     */
    @Excel(name = "微信secret")
    private String wxAppSecret;
    /**
     * 微信参数
     */
    @Excel(name = "微信参数")
    private String wxPayParam;
    /**
     * 极光key
     */
    @Excel(name = "极光key")
    private String jiguangKey;
    /**
     * 极光secret
     */
    @Excel(name = "极光secret")
    private String jiguangSecret;
    /**
     * 开启折首充活动
     */
    @Excel(name = "开启折首充活动")
    private Integer activityRechargeEnabled;
    /**
     * 折扣充值商品id
     */
    @Excel(name = "折扣充值商品id")
    private String activityRechargeProductId;
    /**
     * 一折充值商品的折扣配置
     */
    @Excel(name = "一折充值商品的折扣配置")
    private Integer activityRechargeDiscount;
    /**
     * 开启每日签到
     */
    @Excel(name = "开启每日签到")
    private Integer dailySignEnabled;
    /**
     * 开启每日任务
     */
    @Excel(name = "开启每日任务")
    private Integer dailyTaskEnabled;
    /**
     * 充值钻石数
     */
    @Excel(name = "充值钻石数")
    private Integer initRechargeDiamondAmount;
    /**
     * 免费钻石数
     */
    @Excel(name = "免费钻石数")
    private Integer initFreeDiamondAmount;
    /**
     * 折扣活动序号
     */
    @Excel(name = "折扣活动序号")
    private Integer discountSeqNo;
    /**
     * 微信支付配置信息id
     */
    @Excel(name = "微信支付配置信息id")
    private Integer wxPayInfoId;
    /**
     * 初始赠送视频卡数量
     */
    @Excel(name = "初始赠送视频卡数量")
    private Integer initUserVcardNum;
    /**
     * 通话浮窗自动接通
     */
    @Excel(name = "通话浮窗自动接通")
    private Integer autoAnswerEnabled;
    /**
     * UI模板
     */
    @Excel(name = "UI模板")
    private Integer uiTemplate;
    /**
     * 开放畅聊卡开通
     */
    @Excel(name = "开放畅聊卡开通")
    private Integer chatFreelyCardEnabled;
    @Excel(name = "默认收益比例")
    private Integer settleRatio;
    private String downloadPage;


}
