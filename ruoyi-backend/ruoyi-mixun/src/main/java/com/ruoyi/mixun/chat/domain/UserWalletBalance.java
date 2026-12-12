package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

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
@TableName("w_user_wallet_balance")
public class UserWalletBalance {
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * uid
     */
    private Long uid;

    /**
     * 充值积分
     */
    private Integer rechargePoints;

    /**
     * 免费积分
     */
    private Integer freePoints;

    /**
     * 收益积分
     */
    private Integer revenuePoints;

    /**
     * 会员等级
     */
    private Integer memberLevel;

    /**
     * 最后充值时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date lastRechargeTime;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime freePointsExpiredTime;


    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

}
