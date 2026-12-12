package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.BaseEntity;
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
@TableName("w_product")
@ApiModel(value="Product对象", description="充值商品配置表")
public class Product extends BaseEntity implements Serializable {

private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "商品id")
    private String productId;

    @ApiModelProperty(value = "商品名称")
    private String productName;

    @ApiModelProperty(value = "获得积分数")
    private Integer coinAmount;

    @ApiModelProperty(value = "是否赠送，1：有，0：没有")
    private Integer haveCashback;

    @ApiModelProperty(value = "赠送积分数")
    private Integer cashbackCoinAmount;

    @ApiModelProperty(value = "价格，单位：分")
    private Integer productPrice;

    @ApiModelProperty(value = "状态，0：禁用，1：启用")
    private Integer status;

    @ApiModelProperty(value = "商品折扣")
    private Integer discount;

    @ApiModelProperty(value = "商品类型，1：积分商品，2：vip商品，3: 解锁全集")
    private Integer productType;

    @ApiModelProperty(value = "vip天数")
    private Integer vipDays;

    @ApiModelProperty(value = "权重，用于置顶、排序等")
    private Integer weight;

    @ApiModelProperty(value = "创建者ID")
    private Long creatorId;

    @ApiModelProperty(value = "更新者ID")
    private Long updaterId;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateAt;

    @ApiModelProperty(value = "原价，单位：分")
    private Integer originalProductPrice;

    @ApiModelProperty(value = "是否默认系統商品 0-非默认值 1-默认值")
    private Integer isDefault;

    @ApiModelProperty(value = "文案")
    private String description;

    @ApiModelProperty(value = "角标文案")
    private String cornerDesc;

    @ApiModelProperty(value = "终端 0不区分 1安卓 2ios")
    private Integer osType;

}
