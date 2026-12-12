package com.ruoyi.mixun.chat.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;


/**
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
public class UserWalletLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long uid;

    private Integer logType;

    private Long relatedId;

    private Integer detailType;

    private String detailDesc;

    private Integer beforeCoinAmount;

    private Integer coinAmount;

    private Integer afterCoinAmount;

    private Integer beforeFreeCoinAmount;

    private Integer freeCoinAmount;

    private Integer afterFreeCoinAmount;

    private Integer beforeRevenueCoinAmount;

    private Integer revenueCoinAmount;

    private Integer afterRevenueCoinAmount;

    private LocalDateTime createAt;


}
