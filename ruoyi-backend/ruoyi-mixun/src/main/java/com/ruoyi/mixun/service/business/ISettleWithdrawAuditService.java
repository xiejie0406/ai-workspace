package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.SettleWithdrawAudit;

import java.math.BigDecimal;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
public interface ISettleWithdrawAuditService extends IService<SettleWithdrawAudit> {

    Long addWithdrawDetail(Long uid, BigDecimal deductPointsAmount, BigDecimal withdrawRmb, String account, String s, Integer withdrawChannel, String s1);
}
