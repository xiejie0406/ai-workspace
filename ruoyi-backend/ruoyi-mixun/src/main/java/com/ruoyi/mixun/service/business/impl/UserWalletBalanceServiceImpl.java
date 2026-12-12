package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.google.common.collect.Lists;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.common.enums.PlatTypeEnum;
import com.ruoyi.mixun.common.enums.RechargeChannelEnum;
import com.ruoyi.mixun.common.enums.RechargeStatusEnum;
import com.ruoyi.mixun.common.enums.WalletLogTypeEnum;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.ip.IpUtils;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.constant.ProductTypeConst;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.ConsumeListReply;
import com.ruoyi.mixun.dto.business.ConsumeListReply1;
import com.ruoyi.mixun.dto.business.RechargeListReply;
import com.ruoyi.mixun.exception.*;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.service.pay.PayService;
import com.ruoyi.mixun.util.BuilderHelper;
import com.ruoyi.mixun.vo.business.ConsumeListRequest;
import com.ruoyi.mixun.vo.business.RechargeRequest;
import com.ruoyi.mixun.vo.business.WithdrawParam;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RExpirable;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j(topic = "wallet")
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserWalletBalanceServiceImpl")
public class UserWalletBalanceServiceImpl extends ServiceImpl<UserWalletBalanceMapper, UserWalletBalance> implements IUserWalletBalanceService {

    private static Logger withdrawLogger = LoggerFactory.getLogger("withdraw");

    private static final int BALANCE_UPDATE_RETRY_TIME = 5;
    private static final long BALANCE_UPDATE_RETRY_INTERVAL_IN_MILLIS = 500L;
    private Integer freeCoinValidDays = 30;

    @Value("${mixun.miniapp.app-id:local}")
    private String wxMiniProgramAppId;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private UserWalletLogDao walletLogDao;
    @Autowired
    ProductDao productDao;
    @Autowired
    private RechargeOrderDao rechargeOrderDao;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private IRechargeOrderService rechargeOrderService;
    @Autowired
    private IProductService productService;
    @Autowired
    private @org.springframework.beans.factory.annotation.Qualifier("mixunTransactionManager") DataSourceTransactionManager txManager;
    @Autowired
    TaskDetailDao taskDetailDao;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private ISettleWithdrawDetailService withdrawDetailService;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;
    @Autowired
    private IEventTrackLogService eventTrackLogService;

    @Autowired
    private UserWalletBalanceMapper userWalletBalanceMapper;
    @Autowired
    private ISettleWithdrawAuditService settleWithdrawAuditService;


    @Override
    public Boolean initBalance(Long uid) {
        UserWalletBalance userWalletForceMaster = getUserWalletForceMaster(uid);
        if (Objects.nonNull(userWalletForceMaster)) {
            return true;
        }
        LocalDateTime now = LocalDateTime.now();
        UserWalletBalance wallet = new UserWalletBalance();
        wallet.setUid(uid);
        wallet.setRechargePoints(0);
        wallet.setFreePoints(0);
        wallet.setFreePointsExpiredTime(now);
        wallet.setCreateTime(now);
        wallet.setUpdateTime(now);
        return save(wallet);
    }

    @Override
    public UserWalletBalance getUserWalletForceMaster(Long uid) {
        QueryWrapper<UserWalletBalance> queryWrapper = Wrappers.query();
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

    @Override
    public UserWalletBalance getUserWallet(Long uid, Boolean forceMaster) {
        if (forceMaster) {
            return getUserWalletForceMaster(uid);
        } else {
            return getUserWallet(uid);
        }
    }


    @Override
//    @com.ruoyi.mixun.integration.MixunTransactional
    @com.ruoyi.mixun.integration.MixunTransactional
    public String rechargeAggregate(Long uid, RechargeRequest rechargeParam, CommonParam commonParam) {
        Product product = productDao.getByProductIdAndStatues(rechargeParam.getRechargeProductId());
        if(product == null) throw new CustomException("商品不存在或已下架");
        if(userMapper.selectById(uid) == null) throw new UserNotExistException();
        RechargeOrder order = rechargeOrderService.addRechargeOrder(uid, product, commonParam, "MOCK:" + StringUtils.defaultString(rechargeParam.getPaySource()), StringUtils.defaultString(rechargeParam.getStartSource()), 99);
        order.setRechargeStatus(0); order.setRechargeChannel(99);
        if(!rechargeOrderService.updateById(order)) throw new CustomException("模拟订单创建失败");
        return com.alibaba.fastjson2.JSON.toJSONString(java.util.Map.of("orderId",order.getRechargeId(),"paymentMode","MOCK","paymentStatus","PENDING"));
    }

    public Boolean addFreePoints(Long uid, Integer delta) {
        UserWalletBalance userWalletBalance = getUserWallet(uid);
        Integer freePoints = userWalletBalance.getFreePoints();
        Integer freePointsNew = freePoints + delta;
        boolean result = ChainWrappers.lambdaUpdateChain(getBaseMapper())
                .eq(UserWalletBalance::getUid, uid)
                .eq(UserWalletBalance::getFreePoints, freePoints)
                .set(UserWalletBalance::getFreePoints, freePointsNew)
                .update();
        return result;
    }

    private String buildPayResult(int platType, String payString, String orderId) {
        JSONObject payResult = new JSONObject();
        payResult.put("payType", platType);
        payResult.put("payString", payString);
        payResult.put("orderId", orderId);
        return payResult.toJSONString();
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
    @com.ruoyi.mixun.integration.MixunTransactional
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
     * 钱包账户增加/扣除(包括记录钱包流水)
     *
     * @param uid
     * @param deltaCoinAmount
     * @return
     */
    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public Boolean doCreditWithLog(Long uid, Integer deltaCoinAmount, Integer deltaFreeCoinAmount,
                                   Integer deltaRevenueCoinAmount, Long relatedId, FundSource fundSource, String detailDesc) {

        UserWalletBalance wallet = userWalletBalanceMapper.selectOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
        log.info(" 支付 doCreditWithLog: {}", wallet);
        int coinAmount = wallet.getRechargePoints();
        int newCoinAmount = Math.addExact(coinAmount, deltaCoinAmount);
        int freeCoinAmount = wallet.getFreePoints();
        int newFreeCoinAmount = Math.addExact(freeCoinAmount, deltaFreeCoinAmount);
        int revenuePoints = wallet.getRevenuePoints();
        int newRevenueCoinAmount = Math.addExact(revenuePoints, deltaRevenueCoinAmount);
        if(newCoinAmount < 0 || newFreeCoinAmount < 0 || newRevenueCoinAmount < 0) throw new CustomException("余额不足，禁止负余额");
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
        log.info(" 支付 doCreditWithLog: {}", result);
        if (result) {
            Integer logType = (deltaCoinAmount > 0 || deltaFreeCoinAmount > 0 || deltaRevenueCoinAmount > 0)
                    ? WalletLogTypeEnum.INCOME.getType() : WalletLogTypeEnum.OUTCOME.getType();
            if (!addWalletLog(uid, logType,
                    coinAmount, deltaCoinAmount, newCoinAmount,
                    freeCoinAmount, deltaFreeCoinAmount, newFreeCoinAmount,
                    revenuePoints, deltaRevenueCoinAmount, newRevenueCoinAmount,
                    relatedId, fundSource, detailDesc)) throw new CustomException("钱包流水保存失败");
        }
        return result;
    }

    private void sleep(long milliseconds) {
        try {
            TimeUnit.MILLISECONDS.sleep(milliseconds);
        } catch (InterruptedException e) {
        }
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


    @Override
    public Boolean handleRechargeSuccess(String rechargeId, String channelOrderNo, LocalDateTime payTime,
                                         LocalDateTime notifyTime, Integer rechargeChannel, String mchId, String appId) {
        final RechargeOrder rechargeOrder;
        final User rechargeUser;
        RechargeOrder updateData = new RechargeOrder();
        final String lockName = RedisKeys.LOCK_PREFIX + "recharge_" + rechargeId;
        RLock lock = redissonClient.getLock(lockName);
        if (lock.tryLock()) {
            // 手动开启事务
            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            TransactionStatus status = txManager.getTransaction(def);
            try {
                rechargeOrder = rechargeOrderService.getRechargeOrder(rechargeId);
                if (rechargeOrder == null) {
                    log.warn("根据充值单ID={}找不到对应的充值订单", rechargeId);
//                    String title = "支付回调异常告警";
//                    String content = String.format("\n支付回调异常:充值订单不存在, 订单号 -> %s", rechargeId);
//                    exceptionPushNotify.sendMsg(title, content);
                    //缓存中有订单数据则将订单数据插入表中
//                    RechargeOrder unknowOrder = rechargeOrderCache.getRechargeOrder(rechargeId);
//                    if (null != unknowOrder) {
//                        unknowOrder.setId(null);
//                        rechargeOrderDao.save(unknowOrder);
//                    }
                    throw new RechargeOrderNotExistException();
                }
                rechargeOrder.setPayTime(payTime);
                rechargeOrder.setNotifyTime(notifyTime);
                // 判断用户是否存在
                rechargeUser = userMapper.selectById(rechargeOrder.getUid());
                if (rechargeUser == null) {
                    log.warn("充值回调处理失败，用户uid={}不存在", rechargeOrder.getUid());
                    throw new UserNotExistException();
                }
                Product rechargeProduct = productService.getProductByProductId(rechargeOrder.getProductId());
                if (rechargeProduct == null) {
                    log.error("充值回调处理失败，充值商品{}不存在", rechargeOrder.getProductId());
                    throw new RechargeProductNotExistException();
                }
                //更新订单
                if (rechargeOrder.getRechargeStatus() == RechargeStatusEnum.NOT_PAY.ordinal()) {
                    // 判断用户账户是否存在
                    UserWalletBalance wallet = getUserWallet(rechargeOrder.getUid(), true);
                    if (wallet == null) {
                        log.warn("充值回调处理失败，用户uid={}账户不存在", rechargeOrder.getUid());
                        throw new WalletNotExistException();
                    }
                    log.info("[{}] 充值前 ==> 用户uid={}账户情况: {}", rechargeOrder.getRechargeId(), rechargeOrder.getUid(), wallet);
                    Boolean result = false;
                    Integer productType = rechargeProduct.getProductType();
                    // 1. 更新rechargeOrder的状态
                    updateData.setCoinAmount(rechargeProduct.getCoinAmount() - rechargeProduct.getCashbackCoinAmount());
                    updateData.setVipDays(rechargeProduct.getVipDays());
                    updateData.setChannelOrderNo(channelOrderNo);
                    updateData.setRechargeStatus(RechargeStatusEnum.PAID.ordinal());
                    updateData.setPayTime(rechargeOrder.getPayTime());
                    updateData.setNotifyTime(rechargeOrder.getNotifyTime());
                    updateData.setRechargeChannel(rechargeChannel);
                    updateData.setMchId(mchId);
                    //总积分数-赠送积分数
                    rechargeOrder.setCoinAmount(rechargeProduct.getCoinAmount() - rechargeProduct.getCashbackCoinAmount());
                    rechargeOrder.setVipDays(rechargeProduct.getVipDays());
                    rechargeOrder.setChannelOrderNo(channelOrderNo);
                    //有赠送积分
                    if (rechargeProduct.getHaveCashback() == 1 && rechargeProduct.getCashbackCoinAmount() > 0) {
                        updateData.setCashbackCoinAmount(rechargeProduct.getCashbackCoinAmount());
                        rechargeOrder.setCashbackCoinAmount(rechargeProduct.getCashbackCoinAmount());
                    }
                    if (!rechargeOrderService.updateRechargeOrderById(updateData, rechargeOrder.getId())) {
                        log.warn("更新充值单ID={}状态失败", rechargeId);
                        throw new RuntimeException("更新充值单状态失败");
                    }
                    switch (productType) {
                        case ProductTypeConst.COIN:
                            result = rechargeForCoin(rechargeOrder);
                            break;
//                        case ProductTypeConst.VIP:
//                            result = rechargeForVip(rechargeOrder);
//                            break;
//                        case ProductTypeConst.UNBLOCK_MOVIE:
//                            result = rechargeForUnblockMovie(rechargeOrder);
//                            break;
//                        case ProductTypeConst.ACTIVITY:
//                            result = rechargeForActivity(rechargeOrder);
//                            break;
                        default:
                            break;
                    }
                    //充值任务奖励和更新用户等级
                    Long rechargeAmount = rechargeOrderService.getRechargeAmountByUid(rechargeOrder.getUid(), rechargeOrder.getId());
                    rechargeAmount += rechargeOrder.getRechargeAmount();
                    TaskDetail taskDetail = taskDetailDao.getEnrollReach(rechargeAmount.intValue(), 1);
                    if (Objects.nonNull(taskDetail)) {
//                        Boolean doRecharge = doRecharge(rechargeOrder.getUid(), rechargeOrder.getId(), FundSource.ATTENDANCE, 0, taskDetail.getReward(), 0);
//                        if (!doRecharge) {
//                            log.error("更新钱包失败,充值任务奖励,uid:{}, taskDetail:{}", rechargeOrder.getUid(), taskDetail);
//                        }
                        boolean b = userinfoService.updateMemberLevel(rechargeOrder.getUid(), taskDetail.getLevel());
                        if (!b) {
                            log.error("更新会员等级失败,充值任务奖励,uid:{}, taskDetail:{}", rechargeOrder.getUid(), taskDetail);
                        }
                        //邀请人收益
                        /*User user = userMapper.selectById(rechargeOrder.getUid());
                        if(Objects.nonNull(user)){
                            Long shareUid = user.getShareUid();
                            if((Objects.nonNull(shareUid) && shareUid != 0)){
                                Integer revenuePoints = new BigDecimal(rechargeOrder.getRechargeAmount()).multiply(new BigDecimal("0.2")).intValue();
                                Boolean inviteRevenue = doRecharge(shareUid, shareUid, FundSource.INVITE_REVENUE, 0, 0, revenuePoints);
                                if (!inviteRevenue) {
                                    log.error("更新钱包失败,邀请人收益,uid:{}, taskDetail:{}", rechargeOrder.getUid(), taskDetail);
                                }
                            }
                        }*/
                    }
                    //是否首次充值
                    if (rechargeOrderService.isFirstRecharge(rechargeOrder.getUid())) {
                        CommonParam commonParam = new CommonParam();
                        commonParam.setPlatType(rechargeOrder.getPlatType());
                        commonParam.setMiniAppId(rechargeOrder.getMiniAppId());
                        commonParam.setCh(rechargeOrder.getCh());
                        commonParam.setOaid(rechargeOrder.getOaid());
                        commonParam.setImei(rechargeOrder.getImei());
                        commonParam.setSmid(rechargeOrder.getSmid());
                        commonParam.setMac(rechargeOrder.getMac());
                        eventTrackLogService.insert(rechargeOrder.getUid(), "", EventTypeEnum.first_recharge, commonParam);
                    }
                    //通知渠道kafka
                    channelKafkaSendFacadeService.sendKafkaUserRecharge(rechargeOrder, rechargeUser);


                    if (!result) {
                        log.warn("充值失败，uid:{}, rechargeId:{}, reslut:{}", rechargeOrder.getUid(), rechargeId, result);
                        throw new CustomException("充值失败");
                    }
                    // 提交事务
                    txManager.commit(status);
                    UserWalletBalance walletAfterRecharge = getUserWallet(rechargeOrder.getUid(), true);
                    log.info("[{}] 充值后 ==> 用户uid={}账户情况: {}", rechargeOrder.getRechargeId(), rechargeOrder.getUid(), walletAfterRecharge);
                } else {
                    txManager.commit(status);
                }
            } catch (Exception e) {
                log.error("处理充值回调过程出现异常", e);
                txManager.rollback(status);
                return false;
            } finally {
                lock.unlock();
            }

        } else {
            throw new RuntimeException("加锁失败，充值单ID=" + rechargeId);
        }
        return true;
    }


    /**
     * 充值积分
     *
     * @param rechargeOrder
     * @return
     */
    private Boolean rechargeForCoin(RechargeOrder rechargeOrder) {
        // 增加积分
        int coinAmount = rechargeOrder.getCoinAmount();
        int freeCoinAmount = rechargeOrder.getCashbackCoinAmount();
        if (coinAmount > 0) {
            if (!doRecharge(rechargeOrder.getUid(), rechargeOrder.getId(), FundSource.RECHARGE, coinAmount, freeCoinAmount, 0)) {
                log.warn("充值增加积分失败, 充值单ID={}, uid={}", rechargeOrder.getRechargeId(), rechargeOrder.getUid());
                throw new CustomException("充值增加积分失败");
            }
        }
        return true;
    }


    /**
     * 提现
     *
     * @param uid
     * @param withdrawRmb 提现金额，单位分，未扣提现通道费
     * @return
     */
    @Override
//    @com.ruoyi.mixun.integration.MixunTransactional
    public Boolean withdraw(Long uid, Integer withdrawRmb) {
        if (uid == null || uid < 1) {
            throw new CustomException("uid为空或不合法");
        }
        if (withdrawRmb == null || withdrawRmb < 5000) {
            throw new CustomException("提现金额不能低于50元");
        }
        // 加锁
        final String lockKey = RedisKeys.USER_BALANCE_LOCK_PREFIX + uid;
        RLock rLock = redissonClient.getLock(lockKey);

        try {
            if (!rLock.tryLock(3L, 60L, TimeUnit.SECONDS)) {
                withdrawLogger.warn("获取分布式锁失败，用户uid={}无法提现", uid);
                return false;
            }
            // 手动开启事务
            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
            TransactionStatus status = txManager.getTransaction(def);
            try {
                UserWalletBalance walletBalance = userWalletBalanceMapper.selectOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
                if (Objects.isNull(walletBalance)) {
                    throw new RuntimeException("钱包不存在！");
                }

                // 4. 计算可提现的人民币金额数量（单位分）
                int revenuePoints = walletBalance.getRevenuePoints();
                if (revenuePoints < withdrawRmb) {
                    withdrawLogger.warn("用户uid={}可提现余额不足，当前余额: {}元", uid, String.format("%.2f", revenuePoints / 10.0));//保留两位小数
                    throw new BalanceNotEnoughException("可提现的余额不足");
                }

                // 5. 扣减账户水晶数量
                int deductPointsAmount = withdrawRmb;
                boolean result = doRecharge(uid, uid, FundSource.WITHDRAW, 0, 0, -deductPointsAmount);
                withdrawLogger.info("用户uid={}提现扣减积分: {} ==> {}", uid, deductPointsAmount, result);
                if (!result) {
                    withdrawLogger.warn("用户uid={}提现扣减积分失败，提现失败", uid);
                    throw new RuntimeException("提现扣减积分失败");
                }

                // 6. 记录提现明细
                Long withdrawDetailId = withdrawDetailService.addWithdrawDetail(uid, deductPointsAmount, withdrawRmb,
                        "", "", 1, "");
                if (withdrawDetailId == null) {
                    withdrawLogger.warn("用户uid={}记录提现明细失败", uid);
                    throw new RuntimeException("记录提现明细失败");
                }

                txManager.commit(status);
            } catch (Exception e) {
                withdrawLogger.error("withdraw 事务执行出现异常, uid=" + uid, e);
                txManager.rollback(status);
                throw new RuntimeException("withdraw事务执行出现异常, uid=" + uid);
            }

        } catch (InterruptedException e) {
            withdrawLogger.error("withdraw 获取分布式锁出现异常, uid=" + uid, e);
            return false;
        } catch (Exception e) {
            withdrawLogger.error("withdraw 事务执行出现异常, uid=" + uid, e);
            return false;
        } finally {
            if(rLock.isHeldByCurrentThread()) rLock.unlock();
        }
        return true;
    }


    @Override
    public Boolean withdrawMiBao(Long uid, WithdrawParam param) {
        com.ruoyi.mixun.integration.MockWithdrawService.validateAmount(param == null ? null : param.getWithdrawRmb());
        if (uid == null || uid < 1) {
            throw new CustomException("uid为空或不合法");
        }
        BigDecimal withdrawRmb = param.getWithdrawRmb();

        String account = param.getAccount();
        Integer withdrawChannel = param.getWithdrawChannel();
//        if (withdrawRmb == null || withdrawRmb < 5000) {
//            throw new CustomException("提现金额不能低于50元");
//        }
        // 加锁
        final String lockKey = RedisKeys.USER_BALANCE_LOCK_PREFIX + uid;
        RLock rLock = redissonClient.getLock(lockKey);

        try {
            if (!rLock.tryLock(3L, 60L, TimeUnit.SECONDS)) {
                withdrawLogger.warn("获取分布式锁失败，用户uid={}无法提现", uid);
                return false;
            }
            // 手动开启事务
            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
            TransactionStatus status = txManager.getTransaction(def);
            try {
                UserWalletBalance walletBalance = userWalletBalanceMapper.selectOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
                if (Objects.isNull(walletBalance)) {
                    throw new RuntimeException("钱包不存在！");
                }

                // 4. 计算可提现的人民币金额数量（单位分）
                BigDecimal secretMoney = walletBalance.getSecretMoney();
//                BigDecimal withdrawRmbBy = new BigDecimal(withdrawRmb);
                if (secretMoney.compareTo(withdrawRmb) < 0) {
                    withdrawLogger.warn("用户uid={}可提现余额不足，当前余额: {}元", uid, String.format("%.2f", withdrawRmb));//保留两位小数
                    throw new BalanceNotEnoughException("可提现的余额不足");
                }


                // 计算7天前的日期
                LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
                Date sevenDaysAgoDate = Date.from(sevenDaysAgo.atStartOfDay(ZoneId.systemDefault()).toInstant());
                LambdaQueryWrapper<UserWalletLog> logLambdaQueryWrapper = new LambdaQueryWrapper<UserWalletLog>()
                        .eq(UserWalletLog::getUid, uid)
                        .eq(UserWalletLog::getLogType, 2).ne(UserWalletLog::getDetailType, 4)
                        .gt(UserWalletLog::getCreateAt, sevenDaysAgoDate).orderByDesc(UserWalletLog::getCreateAt);
                List<UserWalletLog> list = walletLogDao.list(logLambdaQueryWrapper);

                QueryWrapper<SettleWithdrawAudit> auditQueryWrapper = new QueryWrapper<SettleWithdrawAudit>().eq("uid", uid).orderByDesc("withdraw_time").last("limit 1");
                SettleWithdrawAudit one = settleWithdrawAuditService.getOne(auditQueryWrapper);
                if(one != null && Integer.valueOf(0).equals(one.getWithdrawStatus())) throw new CustomException("已有待审核提现申请");

                // 使用Stream API优化循环计算总金额
                BigDecimal totalMoney = list.stream()
                        // 添加过滤操作，排除secretMoney为null的情况
                        .filter(userWalletLog -> userWalletLog.getSecretMoney() != null)
                        .map(UserWalletLog::getSecretMoney)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal subtractMoney = secretMoney.subtract(totalMoney);
                if (Objects.nonNull(subtractMoney)){
                    if (subtractMoney.compareTo(withdrawRmb) < 0) {
                        throw new BalanceNotEnoughException("可提现的余额不足");
                    }
                }


//                BigDecimal multipliedValue = withdrawRmb.multiply(new BigDecimal("10"));
//                Integer deductPointsAmount = multipliedValue.intValue();

//                BigDecimal multipliedByHundred = withdrawRmb.multiply(new BigDecimal("100")); // 乘以100
//                BigDecimal roundedToTwoDecimals = multipliedByHundred.setScale(2, RoundingMode.DOWN); // 四舍五入到小数点后两位
//                BigDecimal dividedByTen = roundedToTwoDecimals.divide(new BigDecimal("10"), 2, RoundingMode.DOWN); // 然后除以10并保持两位小数
//                Integer deductPointsAmount = dividedByTen.intValue();

                // 5. 扣减账户密宝数量
                BigDecimal subtract = secretMoney.subtract(withdrawRmb);
                walletBalance.setSecretMoney(subtract);
                int i = userWalletBalanceMapper.updateById(walletBalance);
                if (i != 1) {
                    withdrawLogger.warn("用户uid={}扣减密宝失败", uid);
                    throw new RuntimeException("扣减密宝失败");
                }
//                记录日志
                UserWalletLog userWalletLog = new UserWalletLog();
                userWalletLog.setUid(uid);
                userWalletLog.setLogType(1);
                userWalletLog.setDetailType(4);
                userWalletLog.setDetailDesc("用户提现 -");
                userWalletLog.setSecretMoney(secretMoney);

                userWalletLog.setBeforeCoinAmount(walletBalance.getRechargePoints());
                userWalletLog.setCoinAmount(0);
                userWalletLog.setAfterCoinAmount(walletBalance.getRechargePoints());

                userWalletLog.setBeforeFreeCoinAmount(walletBalance.getFreePoints());
                userWalletLog.setFreeCoinAmount(0);
                userWalletLog.setAfterFreeCoinAmount(walletBalance.getFreePoints());

                userWalletLog.setBeforeRevenueCoinAmount(walletBalance.getRevenuePoints());
                userWalletLog.setRevenueCoinAmount(0);
                userWalletLog.setAfterRevenueCoinAmount(walletBalance.getRevenuePoints());
                userWalletLog.setSecretMoney(withdrawRmb.negate());

                userWalletLog.setCreateAt(LocalDateTime.now());

                // 6. 记录提现明细
//                Long withdrawDetailId = withdrawDetailService.addWithdrawDetail(uid, deductPointsAmount, withdrawRmb,account
//                        , "", withdrawChannel, "");
                Long withdrawDetailId = settleWithdrawAuditService.addWithdrawDetail(uid, withdrawRmb, withdrawRmb, account
                        , "", withdrawChannel, "");
                if (withdrawDetailId == null) {
                    withdrawLogger.warn("用户uid={}记录提现明细失败", uid);
                    throw new RuntimeException("记录提现明细失败");
                }

                userWalletLog.setRelatedId(withdrawDetailId);
                if(!walletLogDao.save(userWalletLog)) throw new CustomException("提现流水保存失败");
                txManager.commit(status);
            } catch (Exception e) {
                withdrawLogger.error("withdraw 事务执行出现异常, uid=" + uid, e);
                txManager.rollback(status);
                throw new RuntimeException("withdraw事务执行出现异常, uid=" + uid);
            }

        } catch (InterruptedException e) {
            withdrawLogger.error("withdraw 获取分布式锁出现异常, uid=" + uid, e);
            return false;
        } catch (Exception e) {
            withdrawLogger.error("withdraw 事务执行出现异常, uid=" + uid, e);
            return false;
        } finally {
            if(rLock.isHeldByCurrentThread()) rLock.unlock();
        }
        return true;
    }


    public boolean doWithdraw(Long uid, Integer crystalAmount) {
        boolean result;
        int retry = 0;
        for (; ; ) {
            log.info("uid={} ==> 提现消耗积分: {} ... {}", uid, crystalAmount, retry);
            result = addCrystalAmount(uid, -1 * crystalAmount);
            log.info("uid={} ==> 提现消耗积分: {} | {} ... {}", uid, crystalAmount, result, retry);
            if (result || ++retry >= BALANCE_UPDATE_RETRY_TIME) {
                break;
            }
            sleep(BALANCE_UPDATE_RETRY_INTERVAL_IN_MILLIS);
        }

        return result;
    }

    /**
     * 增加积分，增加已结算积分字段
     *
     * @param uid
     * @param delta
     * @return
     */
    @Override
    public Boolean addCrystalAmount(Long uid, Integer delta) {
        UserWalletBalance walletBalance = userWalletBalanceMapper.selectOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
        int revenuePoints = walletBalance.getRevenuePoints();
        int newCrystalAmount = revenuePoints + delta;

        boolean result = ChainWrappers.lambdaUpdateChain(getBaseMapper())
                .eq(UserWalletBalance::getUid, uid)
                .eq(UserWalletBalance::getRevenuePoints, revenuePoints)
                .set(UserWalletBalance::getRevenuePoints, newCrystalAmount)
                .update();

        log.info("用户[{}]增加积分: {}，增加前: {}，增加后: {} | 结果：{}", uid, delta, revenuePoints,
                newCrystalAmount, result);

        return result;
    }


    /**
     * 充值列表
     *
     * @param uid
     * @param page
     * @param size
     * @return
     */
    @Override
    public RechargeListReply listRechargeOrders(Long uid, Integer page, Integer size) {
        List<RechargeOrder> rechargeOrders = rechargeOrderDao.getRechargeList(uid, page, size);
        List<RechargeListReply.RechargeInfo> rechargeInfos = Lists.newArrayList();
        if (!CollectionUtils.isEmpty(rechargeOrders)) {
            rechargeOrders.forEach(ro -> {
                rechargeInfos.add(BuilderHelper.of(RechargeListReply.RechargeInfo::new)
                        .with(RechargeListReply.RechargeInfo::setPayAmount, String.valueOf(ro.getRechargeAmount()))
                        .with(RechargeListReply.RechargeInfo::setRechargeDate, ro.getPayTime())
                        .with(RechargeListReply.RechargeInfo::setDiscountTitle, ro.getProductName())
                        .with(RechargeListReply.RechargeInfo::setRechargeTitle, ro.getProductName())
                        .build());
            });
        }
        return BuilderHelper.of(RechargeListReply::new).with(RechargeListReply::setRechargeInfos, rechargeInfos).build();
    }

    @Override
    public ConsumeListReply listConsumeDetails(Long uid, Integer page, Integer size) {

        List<UserWalletLog> walletLogs = walletLogDao.getWalletLogList(uid, WalletLogTypeEnum.OUTCOME.getType(), page, size);
        List<ConsumeListReply.ConsumeInfo> consumeInfos = Lists.newArrayList();
        if (!CollectionUtils.isEmpty(walletLogs)) {
            walletLogs.forEach(wl -> {
                Integer coinAmount = wl.getCoinAmount();
                Integer freeCoinAmount = wl.getFreeCoinAmount();
                Integer revenueCoinAmount = wl.getRevenueCoinAmount();
                Integer money = 0;
                if (coinAmount != null) {
                    money += coinAmount;
                }
                if (freeCoinAmount != null) {
                    money += freeCoinAmount;
                }
                if (revenueCoinAmount != null) {
                    money += revenueCoinAmount;
                }
                consumeInfos.add(BuilderHelper.of(ConsumeListReply.ConsumeInfo::new)
                        .with(ConsumeListReply.ConsumeInfo::setConsumeName, wl.getDetailDesc())
                        .with(ConsumeListReply.ConsumeInfo::setConsumeAmount, money)
                        .with(ConsumeListReply.ConsumeInfo::setConsumeDate, wl.getCreateAt())
                        .build());
            });
        }
        ConsumeListReply consumeListReply = new ConsumeListReply();
        consumeListReply.setConsumeInfos(consumeInfos);
        return consumeListReply;
    }

    @Override
    public ConsumeListReply1 listConsumeDetailsByType(Long uid, ConsumeListRequest param) {
        Integer logType = param.getLogType();
        Integer detailType = 0;
        if (Objects.nonNull(logType)) {
            if (logType == 3) {
                logType = 2;
                detailType = 4;
            }
        }
        Integer page = param.getPage();
        Integer size = param.getSize();

        LambdaQueryWrapper<UserWalletLog> logLambdaQueryWrapper = new LambdaQueryWrapper<UserWalletLog>()
                .eq(UserWalletLog::getUid, uid)
                .eq(Objects.nonNull(logType), UserWalletLog::getLogType, logType)
                .eq(detailType != 0, UserWalletLog::getDetailType, detailType)
                .orderByDesc(UserWalletLog::getCreateAt);

        Page<UserWalletLog> pageDb = walletLogDao.page(new Page<>(page, size), logLambdaQueryWrapper);
        List<UserWalletLog> walletLogs = pageDb.getRecords();

        List<ConsumeListReply1.ConsumeInfo> consumeInfos = Lists.newArrayList();
        if (!CollectionUtils.isEmpty(walletLogs)) {
            walletLogs.forEach(wl -> consumeInfos.add(BuilderHelper.of(ConsumeListReply1.ConsumeInfo::new)
                    .with(ConsumeListReply1.ConsumeInfo::setConsumeName, wl.getDetailDesc())
                    .with(ConsumeListReply1.ConsumeInfo::setConsumeAmount, formatLedgerAmount(wl))
                    .with(ConsumeListReply1.ConsumeInfo::setConsumeDate, wl.getCreateAt())
                    .build()));
        }

        ConsumeListReply1 consumeListReply = new ConsumeListReply1();
        consumeListReply.setConsumeInfos(consumeInfos);
        return consumeListReply;
    }

    /** 各账户桶按实际流水增量展示，密宝与积分分别保留单位，不做余额计算或币种换算。 */
    private static String formatLedgerAmount(UserWalletLog ledger) {
        List<String> parts = Lists.newArrayList();
        if (ledger.getCoinAmount() != null && ledger.getCoinAmount() != 0) {
            parts.add(ledger.getCoinAmount() + "密币");
        }
        if (ledger.getFreeCoinAmount() != null && ledger.getFreeCoinAmount() != 0) {
            parts.add(ledger.getFreeCoinAmount() + "赠送密币");
        }
        if (ledger.getRevenueCoinAmount() != null && ledger.getRevenueCoinAmount() != 0) {
            parts.add(ledger.getRevenueCoinAmount() + "收益积分");
        }
        if (ledger.getSecretMoney() != null && ledger.getSecretMoney().signum() != 0) {
            parts.add(ledger.getSecretMoney().toPlainString() + "密宝");
        }
        return parts.isEmpty() ? "0" : String.join("、", parts);
    }


    @Override
    public Integer checkPaid(Long uid) {
        Integer paid = 0;
        //钱包是否有充值金币,有则返回true
        UserWalletBalance userWallet = getUserWallet(uid);
        if (userWallet != null && userWallet.getRechargePoints() > 0) {
            return RechargeStatusEnum.PAID.ordinal();
        }
        //查询充值记录,返回结果
        paid = rechargeOrderDao.isExistCharge(uid) ? RechargeStatusEnum.PAID.ordinal() : RechargeStatusEnum.NOT_PAY.ordinal();
        return paid;
    }

    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public Integer aggregatePayment(Long uid, Integer consumePints, String reason, Integer detailType) throws InterruptedException {
        if(uid == null || consumePints == null || consumePints < 0) throw new IllegalArgumentException("消费参数无效");
        if(consumePints == 0) return 1;
        UserWalletBalance current=userWalletBalanceMapper.selectOne(new QueryWrapper<UserWalletBalance>().eq("uid",uid).last("FOR UPDATE"));
        if(current == null) throw new CustomException("钱包不存在");
        com.ruoyi.mixun.integration.WalletDebitPlan plan;
        try { plan=com.ruoyi.mixun.integration.WalletDebitPlan.calculate(current.getFreePoints(),current.getRechargePoints(),current.getRevenuePoints(),consumePints); }
        catch(IllegalStateException insufficient){return 0;}
        int changed=userWalletBalanceMapper.update(null,new UpdateWrapper<UserWalletBalance>().eq("uid",uid)
            .eq("free_points",current.getFreePoints()).eq("recharge_points",current.getRechargePoints()).eq("revenue_points",current.getRevenuePoints())
            .set("free_points",current.getFreePoints()-plan.free()).set("recharge_points",current.getRechargePoints()-plan.recharge()).set("revenue_points",current.getRevenuePoints()-plan.revenue()));
        if(changed != 1) throw new CustomException("钱包状态冲突，请重试");
        UserWalletLog log=new UserWalletLog();log.setUid(uid);log.setLogType(WalletLogTypeEnum.OUTCOME.getType());log.setDetailType(detailType);log.setDetailDesc(reason);
        log.setBeforeCoinAmount(current.getRechargePoints());log.setCoinAmount(-plan.recharge());log.setAfterCoinAmount(current.getRechargePoints()-plan.recharge());
        log.setBeforeFreeCoinAmount(current.getFreePoints());log.setFreeCoinAmount(-plan.free());log.setAfterFreeCoinAmount(current.getFreePoints()-plan.free());
        log.setBeforeRevenueCoinAmount(current.getRevenuePoints());log.setRevenueCoinAmount(-plan.revenue());log.setAfterRevenueCoinAmount(current.getRevenuePoints()-plan.revenue());log.setCreateAt(LocalDateTime.now());
        if(!walletLogDao.save(log)) throw new CustomException("消费流水保存失败，已回滚扣款");
        return 1;
    }


    @Override
    public void addAggregatePayment(Long uid, Integer consumePints, String reason, Integer detailType) throws InterruptedException {
        //防止并发登录
        RLock lock = redissonClient.getLock("userwallet:lock:" + uid);

        try {
            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                log.warn("用户消费异常:重复升级群 -> uidBy:{}", uid);
                throw new RuntimeException("请勿重复升级群");
            }

            UserWalletBalance userWallet = getUserWallet(uid, true);
            Integer freePointsBalance = userWallet.getFreePoints();
            Integer rechargePointsBalance = userWallet.getRechargePoints();
            Integer revenuePointsBalance = userWallet.getRevenuePoints();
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
            }
            if (freePointsConsume < 0 || rechargePointsConsume < 0 || revenuePointsConsume < 0) {
                log.error("私聊用户，出现负数,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                        uid, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
                throw new RuntimeException("私聊用户，出现负数!");
            }

//            添加扣钱逻辑
            int rowsAffected = userWalletBalanceMapper.update(
                    userWallet,
                    new UpdateWrapper<UserWalletBalance>()
                            .setSql("recharge_points = recharge_points + " + rechargePointsConsume)
                            .setSql("free_points = free_points + " + freePointsConsume)
                            .eq("uid", uid)
            );


            UserWalletLog userWalletLog = new UserWalletLog();
            userWalletLog.setUid(uid);
            userWalletLog.setLogType(2);
            userWalletLog.setDetailType(detailType);
            userWalletLog.setDetailDesc(reason);

            userWalletLog.setBeforeCoinAmount(userWallet.getRechargePoints());
            userWalletLog.setCoinAmount(consumePints);
            userWalletLog.setAfterCoinAmount(userWallet.getRechargePoints() + revenuePointsConsume);

            userWalletLog.setBeforeFreeCoinAmount(userWallet.getFreePoints());
            userWalletLog.setFreeCoinAmount(freePointsConsume);
            userWalletLog.setAfterFreeCoinAmount(userWallet.getFreePoints() - freePointsConsume);

            userWalletLog.setBeforeRevenueCoinAmount(userWallet.getRevenuePoints());
            userWalletLog.setRevenueCoinAmount(revenuePointsBalance);
            userWalletLog.setAfterRevenueCoinAmount(userWallet.getRevenuePoints() - revenuePointsConsume);

            userWalletLog.setCreateAt(LocalDateTime.now());
            walletLogDao.save(userWalletLog);
        } catch (Exception e) {
            log.error("消耗200积分出现异常", e);
            e.printStackTrace();
            throw e;
        } finally {
            if (lock.isLocked()) {
                lock.unlock();
            }
        }
    }


}
