package com.ruoyi.mixun.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import lombok.Data;

import java.util.Date;

/**
 * @author mac
 */
@Data
public class RechargeOrderCountDto extends BaseEntity {
    private static final long serialVersionUID=1L;
    /** ID */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 充值单ID */
    @Excel(name = "充值单ID" )
    private String rechargeId;
    /** 用户ID */
    @Excel(name = "用户ID" )
    private Long uid;
    /** 商品ID */
    @Excel(name = "商品ID" )
    private String productId;
    /** 商品名称 */
    @Excel(name = "商品名称" )
    private String productName;
    /** 商品金额 */
    @Excel(name = "商品金额" )
    private Long productPrice;
    /** 钻石数量 */
    @Excel(name = "钻石数量" )
    private Long diamondAmount;
    /** 赠送vip天数 */
    @Excel(name = "赠送vip天数" )
    private Integer vipDays;
    /** 充值金额(分) */
    @Excel(name = "充值金额(分)" )
    private Long rechargeAmount;
    /** 充值渠道 */
    @Excel(name = "充值渠道" )
    private Integer rechargeChannel;
    /** 充值IP */
    @Excel(name = "充值IP" )
    private String rechargeIp;
    /** 充值状态 */
    @Excel(name = "充值状态" )
    private Integer rechargeStatus;
    /** 设备ID */
    @Excel(name = "设备ID" )
    private String deviceId;
    /** 渠道 */
    @Excel(name = "渠道" )
    private String ch;
    /** oaid */
    @Excel(name = "oaid" )
    private String oaid;
    /** imei */
    @Excel(name = "imei" )
    private String imei;
    /** smid */
    @Excel(name = "smid" )
    private String smid;
    /** mac */
    @Excel(name = "mac" )
    private String mac;
    /** mac */
    @Excel(name = "appId" )
    private Long appId;
    /** 支付时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
    @Excel(name = "支付时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date payTime;
    /** 回调通知时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss" )
    @Excel(name = "回调通知时间" , width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss" )
    private Date notifyTime;
    /** SDK类型 */
    @Excel(name = "SDK类型" )
    private Integer paySdkType;
    /** 支付通道商户编号 */
    @Excel(name = "支付通道商户编号" )
    private String merchantId;
    /** 免费钻石数量 */
    @Excel(name = "免费钻石数量" )
    private Integer freeDiamondAmount;
    @Excel(name = "钱不够充值时的对方uid" )
    private Integer targetId;
    @Excel(name = "充值来源" )
    private String source;
}
