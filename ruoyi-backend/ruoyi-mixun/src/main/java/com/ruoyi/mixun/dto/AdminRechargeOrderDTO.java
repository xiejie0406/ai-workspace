package com.ruoyi.mixun.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Date;

/**
 * 用户充值记录对象 m_product_order
 *
 * @author meiguang
 * @date 2021-08-09
 */
@Data
@NoArgsConstructor
@ToString
public class AdminRechargeOrderDTO {
        private Long id;
        @ApiModelProperty(value = "充值单ID" )
        private String rechargeId;
        @ApiModelProperty(value = "用户ID" )
        private Long uid;
        @ApiModelProperty(value = "商品ID" )
        private String productId;
        private String productName;
        @ApiModelProperty(value = "商品名称" )
        private String productName11;
        @ApiModelProperty(value = "商品金额" )
        private Integer productPrice;
        @ApiModelProperty(value = "钻石数量" )
        private Integer diamondAmount;
        @ApiModelProperty(value = "充值金额(分)" )
        private Integer rechargeAmount;
        @ApiModelProperty(value = "充值渠道" )
        private Integer rechargeChannel;
        @ApiModelProperty(value = "充值IP" )
        private String rechargeIp;
        @ApiModelProperty(value = "充值状态" )
        private Integer rechargeStatus;
        @ApiModelProperty(value = "设备ID" )
        private String deviceId;
        @ApiModelProperty(value = "渠道" )
        private String ch;
        @ApiModelProperty(value = "imei" )
        private String imei;
        @ApiModelProperty(value = "mac" )
        private String mac;
        @ApiModelProperty(value = "创建时间" )
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        @ApiModelProperty(value = "支付时间" )
        private Date payTime;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        @ApiModelProperty(value = "回调通知时间" )
        private Date notifyTime;
        @ApiModelProperty(value = "SDK类型" )
        private Integer paySdkType;
        @ApiModelProperty(value = "支付通道商户编号" )
        private String merchantId;
        @ApiModelProperty(value = "免费钻石数量" )
        private Integer freeDiamondAmount;
        @ApiModelProperty("商品类型 0-常规钻石充值， 1-折扣商品")
        private Integer productType;
        @ApiModelProperty("首充赠送钻石数")
        private Integer firstCashbackDiamondAmount;

}
