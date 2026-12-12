package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.model.Product;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 平台充值商品配置（包括折扣阶梯商品）对象 m_product
 *
 * @author meiguang
 * @date 2021-08-09
 */
@Data
@NoArgsConstructor
@ToString
public class ProductListDTO extends Product {

    @ApiModelProperty(value = "商品id")
    private String productId;
    @ApiModelProperty(value = "商品名称")
    private String productName;
    @ApiModelProperty(value = "支持支付渠道")
    private Integer productPayChannel;
    @ApiModelProperty(value = "有赠送钻石")
    private Integer haveFreeDiamond;
    @ApiModelProperty(value = "赠送钻石数")
    private Integer freeDiamond;
    @ApiModelProperty(value = "充值钻石数")
    private Integer rechargeDiamond;
    @ApiModelProperty(value = "价格(分)")
    private Integer productPrice;
    @ApiModelProperty(value = "商品折扣")
    private Integer discount;
    @ApiModelProperty(value = "商品类型")
    private Integer productType;
    @ApiModelProperty(value = "所属包")
    private Integer appId;
    private String pkgName;
//        @ApiModelProperty(value = "送视频卡数" )
//        private Integer vcardNum;
//        @ApiModelProperty(value = "vip类型" )
//        private Integer vipType;
//        @ApiModelProperty(value = "vip天数" )
//        private Integer vipDays;

    @ApiModelProperty("用户是否充值过该商品")
    private Boolean hasRecharge;
    @ApiModelProperty("钻石数量")
    private Integer diamondAmount;
    @ApiModelProperty("首充赠送钻石数")
    private Integer firstCashbackDiamondAmount;
//        @ApiModelProperty("赠送视频卡数量")
//        private Integer firstCashbackVideoCards;


}
