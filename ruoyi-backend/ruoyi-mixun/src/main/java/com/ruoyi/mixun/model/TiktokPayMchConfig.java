package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
* 抖音小程序担保支付配置
*
* @author
* @since 2022-10-11
*/
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_tiktok_pay_mch_config")
@ApiModel(value="TiktokPayMchConfig对象", description="抖音小程序担保支付配置")
public class TiktokPayMchConfig implements Serializable {

private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "appId(app/公众号/小程序)")
    private String appId;

    @ApiModelProperty(value = "微信支付商户号")
    private String mchId;

    @ApiModelProperty(value = "支付密钥")
    private String mchSalt;

    @ApiModelProperty(value = "支付令牌")
    private String mchToken;

    @ApiModelProperty(value = "是否启用0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;


}
