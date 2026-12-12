package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.common.enums.WxTradeTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 微信支付商户配置
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("w_wx_pay_mch_config")
@ApiModel(value = "WxPayConfig对象", description = "微信支付商户配置")
public class WxPayMchConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "appId")
    private String appId;

    @ApiModelProperty(value = "微信支付商户号")
    private String mchId;

    @ApiModelProperty(value = "商户支付密钥")
    private String mchSecret;

    @ApiModelProperty(value = "APP JSAPI NATIVE")
    private WxTradeTypeEnum tradeType;

    @ApiModelProperty(value = "0-APP, 1-JSAPI 2-NATIVE")
    private String SignType;

    @ApiModelProperty(value = "是否启用0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;


}
