package com.ruoyi.mixun.admin.service.business;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserWalletBalance;

/**
 * 用户钱包Service接口
 *
 * @author ruoyi
 * @date 2023-03-16
 */
public interface IUserWalletBalanceService extends IService<UserWalletBalance>
{
    /**
     * 查询用户钱包
     *
     * @param id 用户钱包主键
     * @return 用户钱包
     */
    public UserWalletBalance selectUserWalletBalanceById(Long id);

    /**
     * 查询用户钱包列表
     *
     * @param userWalletBalance 用户钱包
     * @return 用户钱包集合
     */
    public List<UserWalletBalance> selectUserWalletBalanceList(UserWalletBalance userWalletBalance);

    /**
     * 新增用户钱包
     *
     * @param userWalletBalance 用户钱包
     * @return 结果
     */
    public int insertUserWalletBalance(UserWalletBalance userWalletBalance);

    /**
     * 修改用户钱包
     *
     * @param userWalletBalance 用户钱包
     * @return 结果
     */
    public int updateUserWalletBalance(UserWalletBalance userWalletBalance);

    /**
     * 批量删除用户钱包
     *
     * @param ids 需要删除的用户钱包主键集合
     * @return 结果
     */
    public int deleteUserWalletBalanceByIds(Long[] ids);

    /**
     * 删除用户钱包信息
     *
     * @param id 用户钱包主键
     * @return 结果
     */
    public int deleteUserWalletBalanceById(Long id);

    public boolean addWalletLog(Long uid, Integer logType,
                                 Integer beforeCoinAmount, Integer deltaCoinAmount, Integer afterCoinAmount,
                                 Integer beforeFreeCoinAmount, Integer deltaFreeCoinAmount, Integer afterFreeCoinAmount,
                                 Integer beforeRevenueCoinAmount, Integer deltaRevenueCoinAmount, Integer afterRevenueCoinAmount,
                                 Long relatedId, FundSource fundSource, String detailDesc);
}
