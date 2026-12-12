package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.dto.SettleWithdrawDetailDto;

import java.util.List;

/**
 * 用户提现记录Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-11
 */
public interface SettleWithdrawDetailMapper extends BaseMapper<SettleWithdrawDetail> {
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


    /**
     * 新增用户提现记录
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 结果
     */
    public int insertSettleWithdrawDetail(SettleWithdrawDetail settleWithdrawDetail);

    /**
     * 修改用户提现记录
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 结果
     */
    public int updateSettleWithdrawDetail(SettleWithdrawDetail settleWithdrawDetail);

    /**
     * 删除用户提现记录
     *
     * @param id 用户提现记录ID
     * @return 结果
     */
    public int deleteSettleWithdrawDetailById(Long id);

    /**
     * 批量删除用户提现记录
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteSettleWithdrawDetailByIds(Long[] ids);

    SettleWithdrawDetailDto selectSettleWithdrawDetailCount(SettleWithdrawDetail settleWithdrawDetail);


}
