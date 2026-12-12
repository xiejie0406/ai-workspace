package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.SettleWithdrawAudit;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.exception.UserNotExistException;
import com.ruoyi.mixun.mapper.SettleWithdrawAuditMapper;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.service.business.ISettleWithdrawAuditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.SettleWithdrawAuditServiceImpl")
public class SettleWithdrawAuditServiceImpl extends ServiceImpl<SettleWithdrawAuditMapper, SettleWithdrawAudit> implements ISettleWithdrawAuditService {
    @Autowired
    private UserMapper userMapper;

    @Override
    public Long addWithdrawDetail(Long uid, BigDecimal deductPointsAmount, BigDecimal withdrawRmb, String account, String s, Integer withdrawChannel, String s1) {
        com.ruoyi.mixun.integration.MockWithdrawService.validateAmount(deductPointsAmount);
        com.ruoyi.mixun.integration.MockWithdrawService.validateAmount(withdrawRmb);
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new UserNotExistException();
        }

        SettleWithdrawAudit settleWithdrawAudit = new SettleWithdrawAudit();
        settleWithdrawAudit.setUid(uid);
        settleWithdrawAudit.setCrystalAmount(deductPointsAmount);
        settleWithdrawAudit.setRmbAmount(withdrawRmb);
        settleWithdrawAudit.setAlipayAccount(account);
        settleWithdrawAudit.setWithdrawStatus(0);
        settleWithdrawAudit.setWithdrawChannel(withdrawChannel);
        settleWithdrawAudit.setWithdrawTime(new Date());
        boolean result = getBaseMapper().insert(settleWithdrawAudit) == 1;

        if (log.isInfoEnabled()) {
            log.info("添加提现记录 ==> uid:{}, crystalAmount:{}, rmbAmount:{}, alipayAccount:{}, nls:{}, " +
                            "withdrawChannel:{}, result:{}",
                    uid, deductPointsAmount, withdrawRmb, account, s, withdrawChannel, result);
        }
        if (!result) throw new IllegalStateException("提现申请保存失败");
        return settleWithdrawAudit.getId();
    }
}
