package com.ruoyi.mixun.service.business;


import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.model.RechargeOrder;

public interface IRechargeOrderService extends IService<RechargeOrder> {

    /**
     * 充值
     *
     * @param uid             用户uid
     * @param rechargeProduct 充值商品
     * @param rechargeChannel 充值渠道
     * @return
     */
    RechargeOrder addRechargeOrder(Long uid, Product rechargeProduct,
                                   CommonParam commonParam, String paySource, String startSource, Integer rechargeChannel);

    /**
     * @param rechargeId
     * @return
     */
    RechargeOrder getRechargeOrder(String rechargeId);

    /**
     * @param rechargeOrder
     * @return
     */
    Boolean updateRechargeOrder(RechargeOrder rechargeOrder);

    Boolean updateRechargeOrderById(RechargeOrder rechargeOrder, Long id);

    public Long getRechargeAmountByUid(Long uid, Long id);

    public Boolean isFirstRecharge(Long uid);


}
