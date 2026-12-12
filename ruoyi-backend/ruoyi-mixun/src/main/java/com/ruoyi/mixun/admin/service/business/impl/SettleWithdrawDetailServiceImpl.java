package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.ISettleWithdrawDetailService;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.dto.SettleWithdrawDetailDto;
import com.ruoyi.mixun.mapper.SettleWithdrawDetailMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户提现记录Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-11
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.SettleWithdrawDetailServiceImpl")
public class SettleWithdrawDetailServiceImpl extends ServiceImpl<SettleWithdrawDetailMapper, SettleWithdrawDetail> implements ISettleWithdrawDetailService {
    @Autowired
    private SettleWithdrawDetailMapper settleWithdrawDetailMapper;

    /**
     * 查询用户提现记录
     *
     * @param id 用户提现记录ID
     * @return 用户提现记录
     */
    @Override
    public SettleWithdrawDetail selectSettleWithdrawDetailById(Long id) {
        return settleWithdrawDetailMapper.selectSettleWithdrawDetailById(id);
    }

    /**
     * 查询用户提现记录列表
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 用户提现记录
     */
    @Override
    public List<SettleWithdrawDetail> selectSettleWithdrawDetailList(SettleWithdrawDetail settleWithdrawDetail) {
        return settleWithdrawDetailMapper.selectSettleWithdrawDetailList(settleWithdrawDetail);
    }

    @Override
    public SettleWithdrawDetailDto selectSettleWithdrawDetailCount(SettleWithdrawDetail settleWithdrawDetail) {
        return settleWithdrawDetailMapper.selectSettleWithdrawDetailCount(settleWithdrawDetail);
    }


    /**
     * 修改用户提现记录
     *
     * @param settleWithdrawDetail 用户提现记录
     * @return 结果
     */
    @Override
    public int updateSettleWithdrawDetail(SettleWithdrawDetail settleWithdrawDetail) {
//        settleWithdrawDetail.setUpdateTime(DateUtils.getNowDate());
        return settleWithdrawDetailMapper.updateSettleWithdrawDetail(settleWithdrawDetail);
    }


}
