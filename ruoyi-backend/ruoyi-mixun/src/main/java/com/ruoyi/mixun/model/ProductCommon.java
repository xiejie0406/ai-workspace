package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;


/**
*
* 充值商品配置表
*
* @author sueyoung
* @since 2022-09-21
*/
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_product_common")
@ApiModel(value="ProductCommon对象", description="用户常用打赏配置表")
public class ProductCommon implements Serializable {

private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "uid")
    private Long uid;

    @ApiModelProperty(value = "商品id")
    private Long productId;

//    @ApiModelProperty(value = "商品名称")
//    private String productName;

//    @ApiModelProperty(value = "商品图片")
//    private String icon;

//    @ApiModelProperty(value = "价格，单位：角")
//    private Integer productPrice;
//
//    @ApiModelProperty(value = "状态，0：禁用，1：启用")
//    private Integer status;
//
//    @ApiModelProperty(value = "商品折扣")
//    private Integer discount;
//
//    @ApiModelProperty(value = "商品类型，1：积分商品，2：vip商品，3: 解锁全集")
//    private Integer productType;
//
//    @ApiModelProperty(value = "权重，用于置顶、排序等")
//    private Integer weight;

//    @ApiModelProperty(value = "创建者ID")
//    private Long creatorId;
//
//    @ApiModelProperty(value = "更新者ID")
//    private Long updaterId;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createAt;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateAt;

//    @ApiModelProperty(value = "原价，单位：分")
//    private Integer originalProductPrice;
//
//    @ApiModelProperty(value = "文案")
//    private String description;
//
//    @ApiModelProperty(value = "角标文案")
//    private String cornerDesc;
//
//    @ApiModelProperty(value = "终端 0不区分 1安卓 2ios")
//    private Integer osType;

}
