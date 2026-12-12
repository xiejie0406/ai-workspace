package com.ruoyi.mixun.dto.business;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.List;

/**
 * @Author: 
 * @Description: 
 * @Date: 2022/8/20 18:03
 */
@ApiModel
@Data
@NoArgsConstructor
@ToString
public class RechargeProductsReply {
    @ApiModelProperty("充值产品列表")
    private List<ProductInfo> productInfos;

    @ApiModel
    @Data
    public static class ProductInfo{
        @ApiModelProperty("商品id")
        private String productId;
        @ApiModelProperty("商品名称")
        private String productName;
        @ApiModelProperty("商品类型")
        private Integer productType;
        @ApiModelProperty("商品描述")
        private String desc;
        @ApiModelProperty("商品角标描述")
        private String cornDesc;
        @ApiModelProperty("商品价格")
        private Integer productPrice;
        @ApiModelProperty("积分数量")
        private Integer coinAmount;
        @ApiModelProperty("vip有效期天数")
        private Integer vipDay;
        @ApiModelProperty("是否选中")
        private Boolean pickOn;
    }
}
