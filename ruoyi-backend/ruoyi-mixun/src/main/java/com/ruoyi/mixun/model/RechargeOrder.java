package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;


/**
*
* 用户充值记录（充值单）
*
* @author sueyoung
* @since 2022-08-15
*/
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_recharge_order")
@ApiModel(value="RechargeOrder对象", description="用户充值记录（充值单）")
public class RechargeOrder extends BaseEntity implements Serializable {

private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "充值单id")
    private String rechargeId;

    @ApiModelProperty(value = "用户UID")
    private Long uid;

    @ApiModelProperty(value = "商品id")
    private String productId;

    @ApiModelProperty(value = "充值商品名称")
    private String productName;

    @ApiModelProperty(value = "商品金额, 单位: 分")
    private Integer productPrice;

    @ApiModelProperty(value = "商品类型：1-积分，2-vip")
    private Integer productPlatType;

    @ApiModelProperty(value = "商品类型：1-积分，2-vip")
    private Integer productType;

    @ApiModelProperty(value = "商品信息快照: 钻石数量")
    private Integer coinAmount;

    @ApiModelProperty(value = "商品信息快照: 首充赠送积分数")
    private Integer cashbackCoinAmount;

    @ApiModelProperty(value = "商品信息快照: 赠送的vip天数")
    private Integer vipDays;

    @ApiModelProperty(value = "充值金额，单位: 分")
    private Integer rechargeAmount;

    @ApiModelProperty(value = "充值渠道: 1-支付宝, 2-微信")
    private Integer rechargeChannel;

    @ApiModelProperty(value = "充值IP")
    private String rechargeIp;

    @ApiModelProperty(value = "充值状态: 0-未支付, 1-已支付")
    private Integer rechargeStatus;

    @ApiModelProperty(value = "渠道单号")
    private String channelOrderNo;

    @ApiModelProperty(value = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime createAt;

    @ApiModelProperty(value = "充值单支付时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime payTime;

    @ApiModelProperty(value = "第三方回调通知时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime notifyTime;

    @ApiModelProperty(value = "推广linkId")
    private String linkId;

    @ApiModelProperty(value = "充值页面来源")
    private String paySource;

    @ApiModelProperty(value = "平台类型：1-微信小程序， 2-抖音小程序")
    private Integer platType;

    @ApiModelProperty(value = "支付商户号")
    private String mchId;

    @ApiModelProperty(value = "小程序appid")
    private String miniAppId;

    @ApiModelProperty(value = "剧集ID")
    private Long movieId;
    @ApiModelProperty(value = "启动来源")
    private String startSource;

    @ApiModelProperty(value = "设备类型")
    private Integer deviceType;

    @ApiModelProperty(value = "分销商ID")
    private Long deptId;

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
}
