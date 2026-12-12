package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.dto.RechargeOrderCountDto;

import java.util.List;

/**
 * 用户充值记录Service接口
 *
 * @author meiguang
 * @date 2021-08-09
 */
public interface IRechargeOrderService extends IService<RechargeOrder> {


    /**
     * 充值记录列表
     *
     * @param uid          用户uid
     * @param rechargeDate 充值日期
     * @return
     */
    List<RechargeOrder> listRechargeOrders(Long uid, String rechargeDate);


    /**
     * 查询用户充值记录
     *
     * @param id 用户充值记录ID
     * @return 用户充值记录
     */
    public RechargeOrder selectRechargeOrderById(Long id);

    /**
     * 查询用户充值记录列表
     *
     * @param productOrder 用户充值记录
     * @return 用户充值记录集合
     */
    public List<RechargeOrder> selectRechargeOrderList(RechargeOrder productOrder);



}
