package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.dto.WithdrawDetailDTO;

import java.util.List;

public interface ISettleWithdrawDetailService extends IService<SettleWithdrawDetail> {
    /**
     * 提现记录列表
     *
     * @param uid
     * @param page
     * @param size
     */
    List<WithdrawDetailDTO> listWithdrawDetails(Long uid, Integer page, Integer size);

//    /**
//     * 添加提现记录
//     *
//     * @param uid
//     * @param crystalAmount
//     * @param rmbAmount
//     * @param alipayAccount
//     * @param bizFee
//     * @return
//     */
//    Long addWithdrawDetail(Long uid, Integer crystalAmount, Integer rmbAmount, String alipayAccount, String bizFee);

    /**
     * 添加提现记录
     *
     * @param uid
     * @param crystalAmount
     * @param rmbAmount
     * @param alipayAccount
     * @param bizFee
     * @param withdrawChannel
     * @return
     */
    Long addWithdrawDetail(Long uid, Integer crystalAmount, Integer rmbAmount, String alipayAccount,
                           String bizFee, Integer withdrawChannel, String nlms);

    /**
     * 用户提现成功的记录的记录数
     *
     * @param uid
     * @return
     */
    Long countWithdrawSuccessRecord(Long uid);

    /**
     * 用户提现失败的记录数
     *
     * @param uid
     * @param fromTime
     * @param toTime
     * @return
     */
    Long countWithdrawFailureRecord(Long uid, String fromTime, String toTime);

    /**
     * 从主库查询提现单
     *
     * @param withdrawDetailId
     * @return
     */
    SettleWithdrawDetail getByIdForceMaster(Long withdrawDetailId);


    void updateWithdrawStatusDelay(long withdrawDetailId);
}
