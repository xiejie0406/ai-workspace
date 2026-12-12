package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserWalletBalance;

import java.util.List;

/**
 * 用户钱包Mapper接口
 *
 * @author ruoyi
 * @date 2023-03-16
 */
public interface UserWalletBalanceMapper extends BaseMapper<UserWalletBalance> {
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
     * 删除用户钱包
     *
     * @param id 用户钱包主键
     * @return 结果
     */
    public int deleteUserWalletBalanceById(Long id);

    /**
     * 批量删除用户钱包
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserWalletBalanceByIds(Long[] ids);
}
