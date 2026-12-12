package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import io.swagger.annotations.ApiModel;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 用户提现审核对象 w_settle_withdraw_audit
 *
 * @author ruoyi
 * @date 2024-06-19
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@TableName("w_settle_withdraw_audit")
@ApiModel(value="SettleWithdrawAudit对象", description="提现审核")
public class SettleWithdrawAudit implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键id */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long uid;

    /** 消耗密宝 */
    @Excel(name = "消耗密宝")
    private BigDecimal crystalAmount;

    /** 提现金额(元) */
    @Excel(name = "提现金额(元)")
    private BigDecimal rmbAmount;

    /** 支付宝 */
    @Excel(name = "支付宝")
    private String alipayAccount;

    /** 提现状态：0-在途，1-成功，2-失败，4-延时发放 */
    @Excel(name = "提现状态：0-在途，1-成功，2-失败，4-延时发放")
    private Integer withdrawStatus;

    /** 提现时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "提现时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date withdrawTime;

    /** 提现渠道，1：支付宝，2：微信 */
    @Excel(name = "提现渠道，1：支付宝，2：微信")
    private Integer withdrawChannel;

    /** 支付宝流水号 */
    @Excel(name = "支付宝流水号")
    private String tradeNo;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /** 更新者 */
    private String updateBy;

}
