package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.constant.WithdrawStatus;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.dto.WithdrawDetailDTO;
import com.ruoyi.mixun.exception.UserNotExistException;
import com.ruoyi.mixun.mapper.SettleWithdrawDetailMapper;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.service.business.ISettleWithdrawDetailService;
import com.ruoyi.mixun.service.business.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.SettleWithdrawDetailServiceImpl")
@Slf4j
public class SettleWithdrawDetailServiceImpl extends ServiceImpl<SettleWithdrawDetailMapper, SettleWithdrawDetail>
        implements ISettleWithdrawDetailService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<WithdrawDetailDTO> listWithdrawDetails(Long uid, Integer page, Integer size) {
        List<SettleWithdrawDetail> withdrawDetails = ChainWrappers.lambdaQueryChain(getBaseMapper())
                .eq(SettleWithdrawDetail::getUid, uid)
                .orderByDesc(SettleWithdrawDetail::getWithdrawTime)
                .page(new Page<>(page, size))
                .getRecords();

        return withdrawDetails.stream().map(this::convertFor).collect(Collectors.toList());
    }

//    @Override
//    public Long addWithdrawDetail(Long uid, Integer crystalAmount, Integer rmbAmount, String alipayAccount,
//                                  String bizFee) {
//        WithdrawDetail withdrawDetail = new WithdrawDetail();
//        withdrawDetail.setUid(uid);
//        withdrawDetail.setCrystalAmount(crystalAmount);
//        withdrawDetail.setRmbAmount(rmbAmount);
//        withdrawDetail.setAlipayAccount(alipayAccount);
//        withdrawDetail.setWithdrawStatus(WithdrawStatus.TRANSIT.ordinal());
//        withdrawDetail.setWithdrawTime(new Date());
//        withdrawDetail.setBizFee(bizFee);
//        boolean result = getBaseMapper().insert(withdrawDetail) == 1;
//
//        if (log.isInfoEnabled()) {
//            log.info("添加提现记录 ==> uid:{}, crystalAmount:{}, rmbAmount:{}, alipayAccount:{}, bizFee:{}, result:{}",
//                    uid, crystalAmount, rmbAmount, alipayAccount, bizFee, result);
//        }
//
//        return withdrawDetail.getId();
//    }

    @Override
    public Long addWithdrawDetail(Long uid, Integer crystalAmount, Integer rmbAmount, String alipayAccount,
                                  String bizFee, Integer withdrawChannel, String nlms) {
        if(crystalAmount == null || crystalAmount <= 0 || rmbAmount == null || rmbAmount <= 0) throw new IllegalArgumentException("提现金额必须为正数");
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new UserNotExistException();
        }

        SettleWithdrawDetail withdrawDetail = new SettleWithdrawDetail();
        withdrawDetail.setUid(uid);
        withdrawDetail.setCrystalAmount(crystalAmount);
        withdrawDetail.setRmbAmount(rmbAmount);
        withdrawDetail.setAlipayAccount(alipayAccount);
        withdrawDetail.setWithdrawStatus(WithdrawStatus.TRANSIT.ordinal());
        withdrawDetail.setWithdrawTime(new Date());
        withdrawDetail.setBizFee(bizFee);
        withdrawDetail.setWithdrawChannel(withdrawChannel);
        withdrawDetail.setNlms(nlms);
        boolean result = getBaseMapper().insert(withdrawDetail) == 1;

        if (log.isInfoEnabled()) {
            log.info("添加提现记录 ==> uid:{}, crystalAmount:{}, rmbAmount:{}, alipayAccount:{}, bizFee:{}, " +
                            "withdrawChannel:{}, result:{}",
                    uid, crystalAmount, rmbAmount, alipayAccount, bizFee, withdrawChannel, result);
        }
        return withdrawDetail.getId();
    }

    @Override
    public Long countWithdrawSuccessRecord(Long uid) {
        QueryWrapper<SettleWithdrawDetail> queryWrapper = Wrappers.query();
        queryWrapper.eq("uid", uid)
                .eq("withdraw_status", 1);
        return count(queryWrapper);
    }

    @Override
    public Long countWithdrawFailureRecord(Long uid, String fromTime, String toTime) {
        QueryWrapper<SettleWithdrawDetail> queryWrapper = Wrappers.query();
        queryWrapper.eq("uid", uid)
                .ge("withdraw_time", fromTime)
                .lt("withdraw_time", toTime)
                .eq("withdraw_status", 2);
        return count(queryWrapper);
    }

    @Override
    public SettleWithdrawDetail getByIdForceMaster(Long withdrawDetailId) {
        QueryWrapper<SettleWithdrawDetail> queryWrapper = Wrappers.query();
        queryWrapper
                .first("/*FORCE_MASTER*/")
                .eq("id", withdrawDetailId);
        return getOne(queryWrapper, false);
    }


    @Override
    public void updateWithdrawStatusDelay(long withdrawDetailId) {
        //发起提现订单异常记录异常状态
        LambdaUpdateWrapper<SettleWithdrawDetail> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SettleWithdrawDetail::getId, withdrawDetailId);
        wrapper.eq(SettleWithdrawDetail::getWithdrawStatus, WithdrawStatus.TRANSIT.ordinal());
        wrapper.set(SettleWithdrawDetail::getWithdrawStatus, WithdrawStatus.DELAY.ordinal());
        update(wrapper);
    }

    private WithdrawDetailDTO convertFor(SettleWithdrawDetail withdrawDetail) {
        WithdrawDetailDTO withdrawDetailDTO = new WithdrawDetailDTO();
        BeanUtils.copyProperties(withdrawDetail, withdrawDetailDTO);
        return withdrawDetailDTO;
    }
}
