package com.ruoyi.mixun.admin.service.business.impl;

import java.time.LocalDateTime;
import java.util.List;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserWalletLog;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.mapper.UserWalletLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.model.UserWalletBalance;

/**
 * 用户钱包Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-16
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserWalletBalanceServiceImpl")
public class UserWalletBalanceServiceImpl extends ServiceImpl<UserWalletBalanceMapper, UserWalletBalance> implements IUserWalletBalanceService
{
    @Autowired
    private UserWalletBalanceMapper userWalletBalanceMapper;
    @Autowired
    private UserWalletLogMapper userWalletLogMapper;

    /**
     * 查询用户钱包
     *
     * @param id 用户钱包主键
     * @return 用户钱包
     */
    @Override
    public UserWalletBalance selectUserWalletBalanceById(Long id)
    {
        return userWalletBalanceMapper.selectUserWalletBalanceById(id);
    }

    /**
     * 查询用户钱包列表
     *
     * @param userWalletBalance 用户钱包
     * @return 用户钱包
     */
    @Override
    public List<UserWalletBalance> selectUserWalletBalanceList(UserWalletBalance userWalletBalance)
    {
        return userWalletBalanceMapper.selectUserWalletBalanceList(userWalletBalance);
    }

    /**
     * 新增用户钱包
     *
     * @param userWalletBalance 用户钱包
     * @return 结果
     */
    @Override
    public int insertUserWalletBalance(UserWalletBalance userWalletBalance)
    {
        userWalletBalance.setCreateTime(LocalDateTime.now());
        return userWalletBalanceMapper.insertUserWalletBalance(userWalletBalance);
    }

    /**
     * 修改用户钱包
     *
     * @param userWalletBalance 用户钱包
     * @return 结果
     */
    @Override
    public int updateUserWalletBalance(UserWalletBalance userWalletBalance)
    {
        userWalletBalance.setUpdateTime(LocalDateTime.now());
        return userWalletBalanceMapper.updateUserWalletBalance(userWalletBalance);
    }

    /**
     * 批量删除用户钱包
     *
     * @param ids 需要删除的用户钱包主键
     * @return 结果
     */
    @Override
    public int deleteUserWalletBalanceByIds(Long[] ids)
    {
        return userWalletBalanceMapper.deleteUserWalletBalanceByIds(ids);
    }

    /**
     * 删除用户钱包信息
     *
     * @param id 用户钱包主键
     * @return 结果
     */
    @Override
    public int deleteUserWalletBalanceById(Long id)
    {
        return userWalletBalanceMapper.deleteUserWalletBalanceById(id);
    }


    /**
     * 记录钱包流水
     *
     * @param uid
     * @param logType
     * @param beforeCoinAmount
     * @param deltaCoinAmount
     * @param afterCoinAmount
     * @param beforeFreeCoinAmount
     * @param deltaFreeCoinAmount
     * @param afterFreeCoinAmount
     * @param relatedId
     * @param fundSource
     * @return
     */
    public boolean addWalletLog(Long uid, Integer logType,
                                 Integer beforeCoinAmount, Integer deltaCoinAmount, Integer afterCoinAmount,
                                 Integer beforeFreeCoinAmount, Integer deltaFreeCoinAmount, Integer afterFreeCoinAmount,
                                 Integer beforeRevenueCoinAmount, Integer deltaRevenueCoinAmount, Integer afterRevenueCoinAmount,
                                 Long relatedId, FundSource fundSource, String detailDesc) {
        UserWalletLog walletLog = new UserWalletLog();
        walletLog.setUid(uid);
        walletLog.setBeforeCoinAmount(beforeCoinAmount);
        walletLog.setCoinAmount(deltaCoinAmount);
        walletLog.setAfterCoinAmount(afterCoinAmount);

        walletLog.setBeforeFreeCoinAmount(beforeFreeCoinAmount);
        walletLog.setFreeCoinAmount(deltaFreeCoinAmount);
        walletLog.setAfterFreeCoinAmount(afterFreeCoinAmount);

        walletLog.setBeforeRevenueCoinAmount(beforeRevenueCoinAmount);
        walletLog.setRevenueCoinAmount(deltaRevenueCoinAmount);
        walletLog.setAfterRevenueCoinAmount(afterRevenueCoinAmount);

        walletLog.setLogType(logType);
        walletLog.setRelatedId(relatedId);
        walletLog.setDetailType(fundSource.getCode());
        walletLog.setDetailDesc(StrUtil.blankToDefault(detailDesc, fundSource.getTypeName()));
        walletLog.setCreateAt(LocalDateTime.now());

        return userWalletLogMapper.insert(walletLog) > 0;
    }

}
