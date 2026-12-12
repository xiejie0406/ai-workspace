package com.ruoyi.mixun.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.mixun.BaseEntity;
import com.ruoyi.mixun.Excel;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * 用户提现记录对象 m_settle_withdraw_detail
 *
 * @author meiguang
 * @date 2021-08-11
 */
@Data
public class SettleWithdrawDetailDto extends BaseEntity {

    private static final long serialVersionUID = 1L;
    /**
     * ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
     * 用户ID
     */
    @Excel(name = "用户ID")
    private Long uid;
    /**
     * 提现消耗水晶
     */
    @Excel(name = "提现消耗水晶")
    private Long crystalAmount;
    /**
     * 提现金额（人民币），单位：分
     */
    @Excel(name = "提现金额", readConverterExp = "人民币")
    private Long rmbAmount;
    /**
     * 支付宝账号
     */
    @Excel(name = "支付宝账号")
    private String alipayAccount;
    /**
     * 提现状态
     */
    @Excel(name = "提现状态")
    private Integer withdrawStatus;
    /**
     * 提现时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Excel(name = "提现时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date withdrawTime;
    /**
     * 商户唯一标识号
     */
    @Excel(name = "商户唯一标识号")
    private String incomeSourceId;
    /**
     * 结算单流水号
     */
    @Excel(name = "结算单流水号")
    private String settlementCode;
    /**
     * 结算明细id
     */
    @Excel(name = "结算明细id")
    private String settlementDetailId;
    /**
     * 结算状态
     */
    @Excel(name = "结算状态")
    private Integer settlementStatus;
    /**
     * 结算单状态描述
     */
    @Excel(name = "结算单状态描述")
    private String settlementStatusTitle;
    /**
     * 错误码
     */
    @Excel(name = "错误码")
    private String payResultCode;
    /**
     * 发放结果描述
     */
    @Excel(name = "发放结果描述")
    private String payResultMsg;
    /**
     * 提现渠道
     */
    @Excel(name = "提现渠道")
    private Integer withdrawChannel;
    /**
     * 大珑企业订单号
     */
    @Excel(name = "大珑企业订单号")
    private String tradeNo;
    /**
     * 扣税后的金额
     */
    @Excel(name = "扣税后的金额")
    private String bizFee;
    @Excel(name = "计算公式")
    private String nlms;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

}
