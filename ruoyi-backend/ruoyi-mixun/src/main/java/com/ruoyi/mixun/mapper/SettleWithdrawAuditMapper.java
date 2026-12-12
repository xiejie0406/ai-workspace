package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.SettleWithdrawAudit;

import java.util.List;

/**
 * 用户提现审核Mapper接口
 * 
 * @author ruoyi
 * @date 2024-06-19
 */
public interface SettleWithdrawAuditMapper extends BaseMapper<SettleWithdrawAudit>
{
    /**
     * 查询用户提现审核
     * 
     * @param id 用户提现审核主键
     * @return 用户提现审核
     */
    public SettleWithdrawAudit selectSettleWithdrawAuditById(Long id);

    /**
     * 查询用户提现审核列表
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 用户提现审核集合
     */
    public List<SettleWithdrawAudit> selectSettleWithdrawAuditList(SettleWithdrawAudit settleWithdrawAudit);

    /**
     * 新增用户提现审核
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 结果
     */
    public int insertSettleWithdrawAudit(SettleWithdrawAudit settleWithdrawAudit);

    /**
     * 修改用户提现审核
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 结果
     */
    public int updateSettleWithdrawAudit(SettleWithdrawAudit settleWithdrawAudit);

    /**
     * 删除用户提现审核
     * 
     * @param id 用户提现审核主键
     * @return 结果
     */
    public int deleteSettleWithdrawAuditById(Long id);

    /**
     * 批量删除用户提现审核
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSettleWithdrawAuditByIds(Long[] ids);
}
