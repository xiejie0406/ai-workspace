package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.ISettleWithdrawAuditService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.SettleWithdrawAudit;
import com.ruoyi.mixun.mapper.SettleWithdrawAuditMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户提现审核Service业务层处理
 * 
 * @author ruoyi
 * @date 2024-06-19
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.SettleWithdrawAuditServiceImpl")
public class SettleWithdrawAuditServiceImpl implements ISettleWithdrawAuditService
{
    @Autowired
    private SettleWithdrawAuditMapper settleWithdrawAuditMapper;

    /**
     * 查询用户提现审核
     * 
     * @param id 用户提现审核主键
     * @return 用户提现审核
     */
    @Override
    public SettleWithdrawAudit selectSettleWithdrawAuditById(Long id)
    {
        return settleWithdrawAuditMapper.selectSettleWithdrawAuditById(id);
    }

    /**
     * 查询用户提现审核列表
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 用户提现审核
     */
    @Override
    public List<SettleWithdrawAudit> selectSettleWithdrawAuditList(SettleWithdrawAudit settleWithdrawAudit)
    {
        return settleWithdrawAuditMapper.selectSettleWithdrawAuditList(settleWithdrawAudit);
    }

    /**
     * 新增用户提现审核
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 结果
     */
    @Override
    public int insertSettleWithdrawAudit(SettleWithdrawAudit settleWithdrawAudit)
    {
        return settleWithdrawAuditMapper.insertSettleWithdrawAudit(settleWithdrawAudit);
    }

    /**
     * 修改用户提现审核
     * 
     * @param settleWithdrawAudit 用户提现审核
     * @return 结果
     */
    @Override
    public int updateSettleWithdrawAudit(SettleWithdrawAudit settleWithdrawAudit)
    {
        settleWithdrawAudit.setUpdateTime(DateUtils.getNowDate());
        return settleWithdrawAuditMapper.updateSettleWithdrawAudit(settleWithdrawAudit);
    }

    /**
     * 批量删除用户提现审核
     * 
     * @param ids 需要删除的用户提现审核主键
     * @return 结果
     */
    @Override
    public int deleteSettleWithdrawAuditByIds(Long[] ids)
    {
        return settleWithdrawAuditMapper.deleteSettleWithdrawAuditByIds(ids);
    }

    /**
     * 删除用户提现审核信息
     * 
     * @param id 用户提现审核主键
     * @return 结果
     */
    @Override
    public int deleteSettleWithdrawAuditById(Long id)
    {
        return settleWithdrawAuditMapper.deleteSettleWithdrawAuditById(id);
    }
}
