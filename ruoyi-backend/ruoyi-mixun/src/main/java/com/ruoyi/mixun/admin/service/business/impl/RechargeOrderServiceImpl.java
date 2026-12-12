package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IRechargeOrderService;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.dto.RechargeOrderCountDto;
import com.ruoyi.mixun.mapper.RechargeOrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户充值记录Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-09
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.RechargeOrderServiceImpl")
public class RechargeOrderServiceImpl extends ServiceImpl<RechargeOrderMapper, RechargeOrder> implements IRechargeOrderService {
    @Autowired
    private RechargeOrderMapper productOrderMapper;


    @Override
    public List<RechargeOrder> listRechargeOrders(Long uid, String rechargeDate) {
        QueryWrapper<RechargeOrder> queryWrapper = Wrappers.query();
        queryWrapper.eq("uid", uid)
                .between("pay_time", rechargeDate + " 00:00:00", rechargeDate + " 23:59:59");

        return getBaseMapper().selectList(queryWrapper);
    }


    /**
     * 查询用户充值记录
     *
     * @param id 用户充值记录ID
     * @return 用户充值记录
     */
    @Override
    public RechargeOrder selectRechargeOrderById(Long id) {
        return productOrderMapper.selectRechargeOrderById(id);
    }

    /**
     * 查询用户充值记录列表
     *
     * @param productOrder 用户充值记录
     * @return 用户充值记录
     */
    @Override
    public List<RechargeOrder> selectRechargeOrderList(RechargeOrder productOrder) {
        return productOrderMapper.selectRechargeOrderList(productOrder);
    }





}
