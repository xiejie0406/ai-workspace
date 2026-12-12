package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.mapper.RechargeOrderMapper;
import com.ruoyi.mixun.service.business.RechargeOrderDao;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 用户充值记录（充值单） 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.RechargeOrderDaoImpl")
public class RechargeOrderDaoImpl extends ServiceImpl<RechargeOrderMapper, RechargeOrder> implements RechargeOrderDao {
    /**
     * 已支付
     */
    private final Integer PAYED = 1;
    /**
     * 未支付
     */
    private final Integer NON_PAY = 0;

    @Override
    public RechargeOrder getRechargeOrder(String rechargeId) {
        return ChainWrappers.lambdaQueryChain(getBaseMapper())
                .first("/*FORCE_MASTER*/")
                .eq(RechargeOrder::getRechargeId, rechargeId)
                .oneOpt()
                .orElse(null);
    }

    @Override
    public Boolean updateRechargeOrder(RechargeOrder rechargeOrder) {
        return getBaseMapper().updateById(rechargeOrder) == 1;
    }

    @Override
    public Boolean updateRechargeOrderById(RechargeOrder rechargeOrder, Long id) {
        UpdateWrapper<RechargeOrder> updateWrapper = Wrappers.update();
        updateWrapper.eq("id", id);
        return getBaseMapper().update(rechargeOrder, updateWrapper) == 1;
    }

    @Override
    public List<RechargeOrder> getRechargeList(Long uid, Integer page, Integer size) {
        return this.lambdaQuery()
                .eq(RechargeOrder::getUid, uid)
                .eq(RechargeOrder::getRechargeStatus, PAYED)
                .orderByDesc(RechargeOrder::getId)
                .page(new Page<>(page, size))
                .getRecords();
    }

    @Override
    public Boolean isExistCharge(Long uid) {
        return this.lambdaQuery()
                .eq(RechargeOrder::getUid, uid)
                .eq(RechargeOrder::getRechargeStatus, PAYED)
                .exists();
    }


    @Override
    public List<RechargeOrder> listAppOrderByPayTime(String miniAppId, String startTime, String endTime) {
        return lambdaQuery().first("/* FORCE_SLAVE */")
                .eq(RechargeOrder::getMiniAppId, miniAppId)
                .ge(RechargeOrder::getPayTime, startTime)
                .le(RechargeOrder::getPayTime, endTime)
                .list();
    }


    @Override
    public List<RechargeOrder> selectNonDeptId(long id, Integer size) {
        return this.lambdaQuery()
                .ge(RechargeOrder::getId, id)
                .last("limit " + size)
                .list();
    }

    @Override
    public boolean updateDeptId(Long id, Long deptId) {
        return this.lambdaUpdate()
                .set(RechargeOrder::getDeptId, deptId)
                .eq(RechargeOrder::getId, id)
                .update();
    }

    @Override
    public Long getLastId() {
        RechargeOrder ro = this.lambdaQuery().orderByDesc(RechargeOrder::getId).last("limit 1").one();
        return ro.getId();
    }
}
