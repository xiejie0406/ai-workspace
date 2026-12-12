package com.ruoyi.mixun.service.business.impl;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.RechargeOrderMapper;
import com.ruoyi.mixun.service.business.IRechargeOrderService;
import com.ruoyi.mixun.service.business.RechargeOrderDao;
import com.ruoyi.mixun.util.IdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.RechargeOrderServiceImpl")
@Slf4j
public class RechargeOrderServiceImpl extends ServiceImpl<RechargeOrderMapper, RechargeOrder> implements IRechargeOrderService {

    @Autowired
    private RechargeOrderDao rechargeOrderDao;

    @Override
    public RechargeOrder addRechargeOrder(Long uid, Product rechargeProduct,
                                          CommonParam commonParam, String paySource, String startSource, Integer rechargeChannel) {
        RechargeOrder rechargeOrder = new RechargeOrder();
//       ProductName()
        rechargeOrder.setProductName(rechargeProduct.getProductName());
        rechargeOrder.setRechargeId(generateOrderId());
        rechargeOrder.setUid(uid);
        rechargeOrder.setProductId(rechargeProduct.getProductId());
        rechargeOrder.setProductPrice(rechargeProduct.getProductPrice());
        //商品表该字段新版本已经是总积分数， 订单表依然还是分开记录
        rechargeOrder.setCoinAmount(rechargeProduct.getCoinAmount() - rechargeProduct.getCashbackCoinAmount());
        rechargeOrder.setCashbackCoinAmount(rechargeProduct.getCashbackCoinAmount());
        rechargeOrder.setVipDays(rechargeProduct.getVipDays());
        rechargeOrder.setProductType(rechargeProduct.getProductType());
        rechargeOrder.setRechargeAmount(rechargeProduct.getProductPrice());
        rechargeOrder.setRechargeChannel(rechargeChannel);
        rechargeOrder.setRechargeIp(commonParam.getIp());
        rechargeOrder.setLinkId(commonParam.getLinkId());
        rechargeOrder.setPaySource(paySource);
        rechargeOrder.setPlatType(commonParam.getPlatType());
        rechargeOrder.setMiniAppId(commonParam.getMiniAppId());
        rechargeOrder.setStartSource(startSource);
        rechargeOrder.setCreateAt(LocalDateTime.now());
        rechargeOrder.setDeptId(commonParam.getDeptId());
        rechargeOrder.setCh(commonParam.getCh());
        rechargeOrder.setOaid(commonParam.getOaid());
        rechargeOrder.setImei(commonParam.getImei());
        rechargeOrder.setSmid(commonParam.getSmid());
        rechargeOrder.setMac(commonParam.getMac());

        if (!rechargeOrderDao.save(rechargeOrder)) {
            log.warn("创建订单失败: {}", rechargeOrder);
            throw new CustomException("创建订单失败");
        }

        if (log.isInfoEnabled()) {
            log.info("创建订单{} ==> uid:{}, rechargeProduct:{}, ip={}, platType={}",
                    rechargeOrder.getRechargeId(), uid, rechargeProduct.getProductId(), commonParam.getIp(), commonParam.getPlatType());
        }

        return rechargeOrder;
    }

    @Override
    public RechargeOrder getRechargeOrder(String rechargeId) {
        return rechargeOrderDao.getRechargeOrder(rechargeId);
    }

    @Override
    public Boolean updateRechargeOrder(RechargeOrder rechargeOrder) {
        return rechargeOrderDao.updateRechargeOrder(rechargeOrder);
    }

    @Override
    public Boolean updateRechargeOrderById(RechargeOrder rechargeOrder, Long id) {
        return rechargeOrderDao.updateRechargeOrderById(rechargeOrder, id);
    }

    private String generateOrderId() {
        return IdGenerator.generate("ORD");
    }


    @Override
    public Long getRechargeAmountByUid(Long uid, Long id) {
        LocalDateTime plus = LocalDateTime.now().plus(-30, ChronoUnit.DAYS);
        LambdaQueryWrapper<RechargeOrder> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.ne(RechargeOrder::getId, id);
        queryWrapper.eq(RechargeOrder::getUid, uid);
        queryWrapper.eq(RechargeOrder::getRechargeStatus, 1);
        queryWrapper.ge(RechargeOrder::getPayTime, plus);
        LongSummaryStatistics collect = this.list(queryWrapper).stream().collect(Collectors.summarizingLong(RechargeOrder::getRechargeAmount));
        return collect.getSum();
    }


    @Override
    public Boolean isFirstRecharge(Long uid) {
        LambdaQueryWrapper<RechargeOrder> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(RechargeOrder::getUid, uid);
        queryWrapper.eq(RechargeOrder::getRechargeStatus, 1);
        List<RechargeOrder> list = this.list(queryWrapper);
        return CollUtil.isEmpty(list);
    }
}
