package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;


/**
*
* 用户钱包流水
*
* @author sueyoung
* @since 2022-08-20
*/
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_user_wallet_log")
@ApiModel(value="UserWalletLog对象", description="用户钱包流水")
public class UserWalletLog implements Serializable {

private static final long serialVersionUID = 1L;

    private Long id;

    @ApiModelProperty(value = "用户uid")
    private Long uid;

    @ApiModelProperty(value = "流水类型：1-支出, 2-收入")
    private Integer logType;

    @ApiModelProperty(value = "关联id")
    private Long relatedId;

    @ApiModelProperty(value = "明细类型： -1-解锁剧集支出, 1-充值， 2-签到")
    private Integer detailType;

    @ApiModelProperty(value = "明细详情：（短剧名+分集序号）")
    private String detailDesc;

    @ApiModelProperty(value = "支出/收入之前的积分数")
    private Integer beforeCoinAmount;

    @ApiModelProperty(value = "支出/收入的积分数")
    private Integer coinAmount;

    @ApiModelProperty(value = "支出/收入之后的积分数")
    private Integer afterCoinAmount;

    @ApiModelProperty(value = "支出/收入之前的赠送积分数")
    private Integer beforeFreeCoinAmount;

    @ApiModelProperty(value = "支出/收入的赠送积分数")
    private Integer freeCoinAmount;

    @ApiModelProperty(value = "支出/收入之后的赠送积分数")
    private Integer afterFreeCoinAmount;

    @ApiModelProperty(value = "密宝收益")
    private BigDecimal secretMoney; // 对应数据库中的 secret_money

    @ApiModelProperty(value = "支出/收入/提现 前的收益积分数")
    private Integer beforeRevenueCoinAmount;

    @ApiModelProperty(value = "支出/收入的收益积分数")
    private Integer revenueCoinAmount;

    @ApiModelProperty(value = "支出/收入/提现 后的收益积分数")
    private Integer afterRevenueCoinAmount;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createAt;


}
