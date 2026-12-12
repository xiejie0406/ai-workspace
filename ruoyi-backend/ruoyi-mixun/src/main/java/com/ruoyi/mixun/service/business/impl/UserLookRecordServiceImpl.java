package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserLookRecord;
import com.ruoyi.mixun.model.UserWalletBalance;
import com.ruoyi.mixun.model.UserWalletLog;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.WxUserApiException;
import com.ruoyi.mixun.mapper.UserLookRecordMapper;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.service.business.*;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 查看用户Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-23
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserLookRecordServiceImpl")
public class UserLookRecordServiceImpl extends ServiceImpl<UserLookRecordMapper, UserLookRecord> implements IUserLookRecordService {
    @Autowired
    private UserLookRecordMapper userLookRecordMapper;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IUserService userService;
    @Autowired
    private UserWalletBalanceMapper userWalletBalanceMapper;
    @Autowired
    private UserWalletLogDao walletLogDao;

    public void unlockUser(Long uidBy, Long targetUid, Integer consumePints) throws Exception {

        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.USER_LOOK_LOCK_PREFIX + uidBy);

        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("用户查看用户消费异常:重复查看 -> uidBy:{}", uidBy);
                throw new WxUserApiException("请勿重复查看");
            }
//            用户钱包表
            UserWalletBalance userWallet = userWalletBalanceService.getUserWallet(uidBy, true);
            Integer freePointsBalance = userWallet.getFreePoints();
            Integer rechargePointsBalance = userWallet.getRechargePoints();
//            收益积分
            Integer revenuePointsBalance = userWallet.getRevenuePoints();
//            1、考虑钱包是否充足
            if (freePointsBalance + rechargePointsBalance + revenuePointsBalance < consumePints) {
                throw new CustomException("积分余额不足，请先去充值！");
            }

            Integer freePointsConsume = userWallet.getFreePoints();
            Integer rechargePointsConsume = userWallet.getRechargePoints();
            Integer revenuePointsConsume = userWallet.getRevenuePoints();
            //汇合支付，先扣免费 再扣充值 再提现
            if (freePointsBalance >= consumePints) {
                freePointsConsume = consumePints;
                rechargePointsConsume = 0;
                revenuePointsConsume = 0;
            } else if (freePointsBalance + rechargePointsBalance >= consumePints) {
                freePointsConsume = freePointsBalance;
                rechargePointsConsume = consumePints - freePointsBalance;
                revenuePointsConsume = 0;
            } else {
                freePointsConsume = freePointsBalance;
                rechargePointsConsume = rechargePointsConsume;
                revenuePointsConsume = consumePints - freePointsBalance - rechargePointsBalance;
            }
            if (freePointsConsume < 0 || rechargePointsConsume < 0 || revenuePointsConsume < 0) {
                log.error("解锁用户，出现负数,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                        uidBy, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
                throw new RuntimeException("解锁用户，出现负数!");
            }
//            if (!userWalletBalanceService.doRecharge(uidBy, targetUid, FundSource.UNBLOCK_USER, -rechargePointsConsume, -freePointsConsume, -revenuePointsConsume)) {
//                log.error("更新钱包失败,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
//                        uidBy, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
//                throw new RuntimeException("解锁用户，消费更新钱包失败!");
//            }
            //邀请人收益
            User user = userService.getById(uidBy);
            if(Objects.nonNull(user)){
                Long shareUid = user.getShareUid();
                if(Objects.nonNull(shareUid) && shareUid != 0 && Objects.nonNull(rechargePointsConsume) && rechargePointsConsume != 0){
//                    精确计算BigDecimal
                    Integer revenuePoints = new BigDecimal(rechargePointsConsume).multiply(new BigDecimal("0.2")).intValue();
                    Boolean inviteRevenue = userWalletBalanceService.doRecharge(shareUid, shareUid, FundSource.INVITE_REVENUE, 0, 0, revenuePoints);
                    if (!inviteRevenue) {
                        log.error("更新钱包失败,邀请人收益,uid:{}, revenuePoints:{}", shareUid, revenuePoints);
                    }
                }
            }

            int rowsAffected = userWalletBalanceMapper.update(
                    userWallet,
                    new UpdateWrapper<UserWalletBalance>()
                            .setSql("recharge_points = recharge_points - " + rechargePointsConsume)
                            .setSql("free_points = free_points - " + freePointsConsume)
                            .eq("uid", uidBy)
            );
            if (rowsAffected >0){
                UserWalletLog userWalletLog = new UserWalletLog();
                userWalletLog.setUid(uidBy);
                userWalletLog.setLogType(1);
                userWalletLog.setDetailType(12);
                userWalletLog.setDetailDesc("解锁用户");
//                userWalletLog.setRelatedId();

                userWalletLog.setBeforeCoinAmount(userWallet.getRechargePoints());
                userWalletLog.setCoinAmount(-consumePints);
                userWalletLog.setAfterCoinAmount(userWallet.getRechargePoints() - rechargePointsConsume);

                userWalletLog.setBeforeFreeCoinAmount(userWallet.getFreePoints());
                userWalletLog.setFreeCoinAmount(0);
                userWalletLog.setAfterFreeCoinAmount(userWallet.getFreePoints() - freePointsConsume);

                userWalletLog.setBeforeRevenueCoinAmount(userWallet.getRevenuePoints());
                userWalletLog.setRevenueCoinAmount(0);
                userWalletLog.setAfterRevenueCoinAmount(userWallet.getRevenuePoints() - revenuePointsConsume);

                userWalletLog.setCreateAt(LocalDateTime.now());
                walletLogDao.save(userWalletLog);
            }


            //查看记录
            UserLookRecord userLookRecord = new UserLookRecord();
            userLookRecord.setUid(uidBy);
            userLookRecord.setTargetUid(targetUid);
            userLookRecord.setLookTime(new Date());
            insertUserLookRecord(userLookRecord);

        } catch (Exception e) {
            log.error("消耗20积分查看用户资料API出现异常", e);
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }
    }

    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    @Override
    public UserLookRecord selectUserLookRecordByBId(Long bId) {
        return userLookRecordMapper.selectUserLookRecordById(bId);
    }

    /**
     * 查询查看用户列表
     *
     * @param userLookRecord 查看用户
     * @return 查看用户
     */
    @Override
    public List<UserLookRecord> selectUserLookRecordList(UserLookRecord userLookRecord) {
        return userLookRecordMapper.selectUserLookRecordList(userLookRecord);
    }

    /**
     * 新增查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    @Override
    public int insertUserLookRecord(UserLookRecord userLookRecord) {
        return userLookRecordMapper.insertUserLookRecord(userLookRecord);
    }

    /**
     * 修改查看用户
     *
     * @param userLookRecord 查看用户
     * @return 结果
     */
    @Override
    public int updateUserLookRecord(UserLookRecord userLookRecord) {
        return userLookRecordMapper.updateUserLookRecord(userLookRecord);
    }

    /**
     * 批量删除查看用户
     *
     * @param bIds 需要删除的查看用户主键
     * @return 结果
     */
    @Override
    public int deleteUserLookRecordByBIds(Long[] bIds) {
        return userLookRecordMapper.deleteUserLookRecordByIds(bIds);
    }

    /**
     * 删除查看用户信息
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    @Override
    public int deleteUserLookRecordByBId(Long bId) {
        return userLookRecordMapper.deleteUserLookRecordById(bId);
    }


    /*查询被查看的数量*/
    @Override
    public int BuyNumber(Map<String, Object> info) {
        return userLookRecordMapper.BuyNumber(info);
    }


    /*查询我们的openid*/
    @Override
    public List selectOpenid(Map<String, Object> info) {
        return userLookRecordMapper.selectOpenid(info);
    }


    /*添加我们的这种绑定的关系*/
    @Override
    public int insertbind(HashMap<String, Object> bind) {
        return userLookRecordMapper.insertbind(bind);
    }


    /*查询已经被绑定过了*/
    @Override
    public List selectbind(HashMap<String, Object> bind) {
        return userLookRecordMapper.selectbind(bind);
    }


    /*查询购买人*/
    @Override
    public List<Map> selectUserbybuy(String openid) {
        return userLookRecordMapper.selectUserbybuy(openid);
    }

    //查询一个月的日期
    @Override
    public List<Map> selectbuy() {
        return userLookRecordMapper.selectbuy();
    }

    //修改状态
    @Override
    public int updatebuystatus(HashMap<String, Object> bind) {
        return userLookRecordMapper.updatebuystatus(bind);
    }
}
