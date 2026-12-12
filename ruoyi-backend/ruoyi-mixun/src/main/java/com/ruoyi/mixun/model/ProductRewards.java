package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import lombok.*;

import java.io.Serializable;
import java.util.Date;

/**
 * 打赏商品对象 w_product_rewards
 *
 * @author ruoyi
 * @date 2024-06-18
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_product_rewards")
@ApiModel(value="Rewards对象", description="打赏商品配置表")
public class ProductRewards implements Serializable {
    private static final long serialVersionUID = 1156L;

    /** 主键id */
    private Long id;

    /** 商品id */
    @Excel(name = "商品id")
    private Long productId;

    /** 商品名称 */
    @Excel(name = "商品名称")
    private String productName;

    /** 商品头像 */
    @Excel(name = "商品头像")
    private String icon;

    /** 价格，单位：角 */
    @Excel(name = "价格，单位：角")
    private Long productPrice;

    /** 状态，0：禁用，1：启用 */
    @Excel(name = "状态，0：禁用，1：启用")
    private Integer status;

    /** 商品折扣 */
    @Excel(name = "商品折扣")
    private Long discount;

    /** 商品类型，1：积分商品，2：vip商品 */
    @Excel(name = "商品类型，1：积分商品，2：vip商品")
    private Integer productType;

    /** 权重，用于置顶、排序等 */
    @Excel(name = "权重，用于置顶、排序等")
    private Long weight;

    /** 原价，单位：分 */
    @Excel(name = "原价，单位：分")
    private Long originalProductPrice;

    /** 创建者ID */
    private Long creatorId;

    /** 更新者ID */
    private Long updaterId;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createAt;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateAt;


}
