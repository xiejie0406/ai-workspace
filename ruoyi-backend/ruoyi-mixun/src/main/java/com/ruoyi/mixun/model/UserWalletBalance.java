package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * 用户钱包对象 w_user_wallet_balance
 *
 * @author ruoyi
 * @date 2023-03-16
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value="UserWalletBalance", description="平台用户钱包 ")
@TableName("w_user_wallet_balance")
public class UserWalletBalance extends BaseEntity{
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * uid
     */
    @Excel(name = "uid")
    private Long uid;

    /**
     * 充值积分
     */
    @Excel(name = "充值积分")
    @ApiModelProperty(value = "充值积分")
    private Integer rechargePoints;

    /**
     * 免费积分
     */
    @Excel(name = "免费积分")
    @ApiModelProperty(value = "免费积分")
    private Integer freePoints;

    /**
     * 收益积分
     */
    @Excel(name = "收益积分")
    @ApiModelProperty(value = "收益积分")
    private Integer revenuePoints;

    @ApiModelProperty(value = "密宝收益")
    private BigDecimal secretMoney; // 对应数据库中的 secret_money
    /**
     * 会员等级
     */
    @Excel(name = "会员等级")
    @ApiModelProperty(value = "会员等级")
    private Integer memberLevel;

    /**
     * 最后充值时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "最后充值时间", width = 30, dateFormat = "yyyy-MM-dd")
    @ApiModelProperty(value = "最后充值时间")
    private Date lastRechargeTime;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "免费积分过期时间", width = 30, dateFormat = "yyyy-MM-dd")
    @ApiModelProperty(value = "免费积分过期时间")
    private LocalDateTime freePointsExpiredTime;


    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

}
