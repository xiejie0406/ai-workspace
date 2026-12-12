package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.RechargeOrder;

import java.util.List;

/**
 * <p>
 * 用户充值记录（充值单） 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
public interface RechargeOrderDao extends IService<RechargeOrder> {

    RechargeOrder getRechargeOrder(String rechargeId);

    Boolean updateRechargeOrder(RechargeOrder rechargeOrder);

    Boolean updateRechargeOrderById(RechargeOrder rechargeOrder, Long id);

    List<RechargeOrder> getRechargeList(Long uid, Integer page, Integer size);

    /**
     * 是否充值过
     *
     * @param uid
     * @return
     */
    Boolean isExistCharge(Long uid);

    List<RechargeOrder> listAppOrderByPayTime(String miniAppId, String startTime, String endTime);

    List<RechargeOrder> selectNonDeptId(long id, Integer size);

    boolean updateDeptId(Long id, Long deptId);

    Long getLastId();

}
