package com.ruoyi.mixun.chat.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.chat.constant.FundSource;
import com.ruoyi.mixun.chat.constant.RedisKeys;
import com.ruoyi.mixun.chat.constant.WalletLogTypeEnum;
import com.ruoyi.mixun.chat.domain.UserWalletBalance;
import com.ruoyi.mixun.chat.domain.UserWalletLog;
import com.ruoyi.mixun.chat.exception.CustomException;
import com.ruoyi.mixun.chat.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.chat.service.IUserWalletBalanceService;
import com.ruoyi.mixun.chat.service.UserWalletLogDao;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j(topic = "wallet")
@com.ruoyi.mixun.integration.MixunEnabled
/** 原独立聊天钱包实现保留供对照；不注册Bean，运行统一调用主业务钱包服务。 */
@Deprecated
public class UserWalletBalanceServiceImpl extends ServiceImpl<UserWalletBalanceMapper, UserWalletBalance> implements IUserWalletBalanceService {

    private static final int BALANCE_UPDATE_RETRY_TIME = 5;
    private static final long BALANCE_UPDATE_RETRY_INTERVAL_IN_MILLIS = 500L;
    private Integer freeCoinValidDays = 30;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private UserWalletLogDao walletLogDao;
    @Autowired
    private UserWalletBalanceMapper userWalletBalanceMapper;



    public void aggregatePayment(Long uidFrom, Long relationUid, Integer consumePints) throws Exception{
        //防止并发登录
        RLock lock = redissonClient.getLock(RedisKeys.USER_PRIVATE_LOCK_PREFIX + uidFrom + "_" + relationUid);

        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("用户私聊用户消费异常:重复私聊 -> uidBy:{}", uidFrom);
                throw new RuntimeException("请勿重复私聊");
            }

            UserWalletBalance userWallet = getUserWallet(uidFrom, true);
            Integer freePointsBalance = userWallet.getFreePoints();
            Integer rechargePointsBalance = userWallet.getRechargePoints();
            Integer revenuePointsBalance = userWallet.getRevenuePoints();
            if (freePointsBalance + rechargePointsBalance + revenuePointsBalance < consumePints) {
                throw new CustomException("密币余额不足，请先去充值！");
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
            }
            if (freePointsConsume < 0 || rechargePointsConsume < 0 || revenuePointsConsume < 0) {
                log.error("私聊用户，出现负数,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                        uidFrom, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
                throw new RuntimeException("私聊用户，出现负数!");
            }
//            if (!doRecharge(uidFrom, relationUid, FundSource.CHAT_EXPIRE, -rechargePointsConsume, -freePointsConsume, -revenuePointsConsume)) {
//                log.error("更新钱包失败,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
//                        uidFrom, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
//                throw new RuntimeException("私聊用户，消费更新钱包失败!");
//            }

//            添加扣钱逻辑
            int rowsAffected = userWalletBalanceMapper.update(
                    userWallet,
                    new UpdateWrapper<UserWalletBalance>()
                            .setSql("recharge_points = recharge_points - " + rechargePointsConsume)
                            .setSql("free_points = free_points - " + freePointsConsume)
                            .eq("uid", uidFrom)
            );
            if (rowsAffected >0){
                UserWalletLog userWalletLog = new UserWalletLog();
                userWalletLog.setUid(uidFrom);
                userWalletLog.setLogType(1);
                userWalletLog.setDetailType(21);
                userWalletLog.setDetailDesc("聊天消耗");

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

        } catch (Exception e) {
            log.error("消耗2积分私聊用户出现异常", e);
            e.printStackTrace();
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }

    }


    @Override
    public UserWalletBalance getUserWallet(Long uid, Boolean forceMaster) {
        if (forceMaster) {
            return getUserWalletForceMaster(uid);
        } else {
            return getUserWallet(uid);
        }
    }


    @Override
    public UserWalletBalance getUserWalletForceMaster(Long uid) {
        QueryWrapper<UserWalletBalance> queryWrapper = Wrappers.query();
//        强制使用主数据库进行查询（查询用户的钱包）
        queryWrapper
                .first("/*FORCE_MASTER*/")
                .eq("uid", uid)
                .last("LIMIT 1");
        return getOne(queryWrapper, false);
    }

    @Override
    public UserWalletBalance getUserWallet(Long uid) {
        QueryWrapper<UserWalletBalance> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .last("LIMIT 1");
        return getOne(queryWrapper, false);
    }


    private void sleep(long milliseconds) {
        try {
            TimeUnit.MILLISECONDS.sleep(milliseconds);
        } catch (InterruptedException e) {
        }
    }

    /**
     * 钱包账户增加/扣除(包括记录钱包流水)
     *
     * @param uid
     * @param deltaCoinAmount
     * @return
     */
    @Override
    public Boolean doCreditWithLog(Long uid, Integer deltaCoinAmount, Integer deltaFreeCoinAmount,
                                   Integer deltaRevenueCoinAmount, Long relatedId, FundSource fundSource, String detailDesc) {
        UserWalletBalance wallet = getUserWallet(uid, true);
        int coinAmount = wallet.getRechargePoints();
        int newCoinAmount = coinAmount + deltaCoinAmount;
        int freeCoinAmount = wallet.getFreePoints();
        int newFreeCoinAmount = freeCoinAmount + deltaFreeCoinAmount;

        int revenuePoints = wallet.getRevenuePoints();
        int newRevenueCoinAmount = revenuePoints + deltaRevenueCoinAmount;
        LocalDateTime freeCoinExpiredTime = null;
        if (deltaFreeCoinAmount > 0) {
            freeCoinExpiredTime = LocalDateTime.now().plus(freeCoinValidDays, ChronoUnit.DAYS);
        }
        boolean result = ChainWrappers.lambdaUpdateChain(getBaseMapper())
                .eq(UserWalletBalance::getUid, uid)
                .eq(0 != deltaCoinAmount, UserWalletBalance::getRechargePoints, coinAmount)
                .eq(0 != deltaFreeCoinAmount, UserWalletBalance::getFreePoints, freeCoinAmount)
                .eq(0 != deltaRevenueCoinAmount, UserWalletBalance::getRevenuePoints, revenuePoints)
                .set(0 != deltaCoinAmount, UserWalletBalance::getRechargePoints, newCoinAmount)
                .set(0 != deltaFreeCoinAmount, UserWalletBalance::getFreePoints, newFreeCoinAmount)
                .set(0 != deltaRevenueCoinAmount, UserWalletBalance::getRevenuePoints, newRevenueCoinAmount)
                .set(null != freeCoinExpiredTime, UserWalletBalance::getFreePointsExpiredTime, freeCoinExpiredTime)
                .set(fundSource.equals(FundSource.RECHARGE), UserWalletBalance::getLastRechargeTime, new Date())
                .update();
        if (result) {
            Integer logType = (deltaCoinAmount > 0 || deltaFreeCoinAmount > 0 || deltaRevenueCoinAmount > 0)
                    ? WalletLogTypeEnum.INCOME.getType() : WalletLogTypeEnum.OUTCOME.getType();
            addWalletLog(uid, logType,
                    coinAmount, deltaCoinAmount, newCoinAmount,
                    freeCoinAmount, deltaFreeCoinAmount, newFreeCoinAmount,
                    revenuePoints, deltaRevenueCoinAmount, newRevenueCoinAmount,
                    relatedId, fundSource, detailDesc);
        }
        return result;
    }

    /**
     * 充值/赠送
     *
     * @param uid
     * @param relatedId
     * @param fundSource
     * @param coinAmount
     * @return
     */
    @Override
    public Boolean doRecharge(Long uid, Long relatedId, FundSource fundSource, Integer coinAmount, Integer freeCoinAmount, Integer freeRevenueAmount) {
        String balanceLockName = RedisKeys.LOCK_PREFIX + "balance_" + uid;
        RLock balanceLock = redissonClient.getLock(balanceLockName);
        boolean result;
        if (balanceLock.tryLock()) {
            try {
                int retry = 0;
                for (; ; ) {
                    log.info("uid={} ==> 增加积分: {},... retry: {}", uid, coinAmount, retry);
                    result = doCreditWithLog(uid, coinAmount, freeCoinAmount, freeRevenueAmount, relatedId, fundSource, "");
                    log.info("uid={} ==> 增加积分: {}, ... retry: {}, result{}", uid, coinAmount, retry, result);
                    if (result || ++retry >= BALANCE_UPDATE_RETRY_TIME) {
                        break;
                    }
                    sleep(BALANCE_UPDATE_RETRY_INTERVAL_IN_MILLIS);
                }
            } catch (Exception e) {
                log.warn("更新账户积分余额异常->uid:{}, fundName:{}, relateId:{}, coinAmount:{},ex:{}", uid, fundSource.getTypeName(), relatedId, coinAmount, e);
                throw new CustomException("更新账户积分余额异常");
            } finally {
                balanceLock.unlock();
            }
        } else {
            throw new CustomException("更新账户积分余额失败，无法获得锁");
        }

        return result;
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
    private boolean addWalletLog(Long uid, Integer logType,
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

        return walletLogDao.save(walletLog);
    }
}
