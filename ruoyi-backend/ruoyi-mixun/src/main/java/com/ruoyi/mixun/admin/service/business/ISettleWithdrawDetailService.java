package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.dto.SettleWithdrawDetailDto;

import java.util.List;

/**
 * 用户提现记录Service接口
 *
 * @author meiguang
 * @date 2021-08-11
 */
public interface ISettleWithdrawDetailService extends IService<SettleWithdrawDetail> {
    /**
     * 查询用户提现记录
     *
     * @param id 用户提现记录ID
     * @return 用户提现记录
     */
    public SettleWithdrawDetail selectSettleWithdrawDetailById(Long id);

    /**
     * 查询用户提现记录列表
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 用户提现记录集合
     */
    public List<SettleWithdrawDetail> selectSettleWithdrawDetailList(SettleWithdrawDetail settleWithdrawDetail);


    public SettleWithdrawDetailDto selectSettleWithdrawDetailCount(SettleWithdrawDetail settleWithdrawDetail);


    /**
     * 修改用户提现记录
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 结果
     */
    public int updateSettleWithdrawDetail(SettleWithdrawDetail settleWithdrawDetail);

}
