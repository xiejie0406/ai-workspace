//package com.ruoyi.config.log;
//
//import cn.hutool.core.date.SystemClock;
//import com.alibaba.fastjson.JSONObject;
//import com.google.common.collect.Maps;
//import com.ruoyi.common.constant.RedisKeys;
//import com.ruoyi.constant.RechargeChannel;
//import com.ruoyi.domain.AppInfo;
//import com.ruoyi.domain.AppWxPayInfo;
//import com.ruoyi.domain.ProductOrder;
//import com.ruoyi.service.AppInfoService;
//import com.ruoyi.service.ProductOrderService;
//import com.ruoyi.service.WxPayInfoService;
//import com.ruoyi.utils.DateUtil;
//import lombok.Data;
//import lombok.extern.slf4j.Slf4j;
//import org.redisson.api.RBucket;
//import org.redisson.api.RLock;
//import org.redisson.api.RedissonClient;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
//import org.springframework.stereotype.Component;
//
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.Map;
//import java.util.Optional;
//import java.util.concurrent.TimeUnit;
//
///**
// * 微信充值订单监控
// */
//@Component
//@Slf4j(topic = "job")
//public class RechargeMonitor {
//
//    @Autowired
//    private ProductOrderService productOrderService;
//    @Autowired
//    private WxPayInfoService wxPayInfoService;
//    @Autowired
//    private RedissonClient redissonClient;
//    @Autowired
//    private DingDingLogPushHandler dingDingLogPushHandler;
//
//    @Autowired
//    @Qualifier(value = "ioThreadPoolTaskExecutor")
//    private ThreadPoolTaskExecutor ioThreadPoolTaskExecutor;
//
//    @Value("${recharge.notify.failure_percent}")
//    private int failurePercent;
//
//    @Value("${recharge.notify.order_count}")
//    private int notifyOrderCount;
//
//    @Value("${recharge.enabled}")
//    private boolean jobEnabled;
//    @Autowired
//    private AppInfoService appInfoService;
//
//
//    @Scheduled(cron = "0 0/10 * * * ?")
//    public void monitor() {
//
//        if (!jobEnabled) {
//            return;
//        }
//
//        log.info("[微信充值订单监控] start---");
//
//        String key = RedisKeys.RECHARGE_MONITOR_LOCK;
//        RLock rLock = redissonClient.getLock(key);
//        try {
//            if (!rLock.tryLock(5L, 300L, TimeUnit.SECONDS)) {
//                log.info("[微信充值订单监控] 已被其它实例执行，定时任务退出");
//                return;
//            }
//
//            LocalDateTime s = LocalDateTime.now().minusMinutes(10);
//            LocalDateTime d = LocalDateTime.now();
//
//            List<ProductOrder> orders = productOrderService.lambdaQuery()
//                    .eq(ProductOrder::getRechargeChannel, 2)
//                    .gt(ProductOrder::getCreateTime, s)
//                    .lt(ProductOrder::getCreateTime, d)
//                    .list();
//            if (orders == null || orders.size() <= 0) {
//                return;
//            }
//
//            log.info("[微信充值订单监控] order size:{}", orders.size());
//
//            Map<String, Monitor> monitorMap = Maps.newHashMap();
//            for (ProductOrder order : orders) {
//                if (order.getRechargeChannel() != 2) {
//                    continue;
//                }
//                Monitor m = monitorMap.get(order.getMerchantId());
//                if (m == null) {
//                    m = new Monitor();
//                    m.setMerchantId(order.getMerchantId());
//                }
//                m.setOrderCount(m.getOrderCount() + 1);
//                if (order.getRechargeStatus() != 1) {
//                    m.setFailureCount(m.getFailureCount() + 1);
//                }
//                monitorMap.put(order.getMerchantId(), m);
//            }
//
//            log.info("[微信充值订单监控] monitor:{}", JSONObject.toJSON(monitorMap));
//
//            for (Monitor m : monitorMap.values()) {
//                int percent = Math.round(((float) m.failureCount / (float) m.orderCount) * 100);
//                if (m.orderCount >= notifyOrderCount && percent >= failurePercent) {
//                    Optional<AppWxPayInfo> appWxPayInfoOptional = wxPayInfoService.lambdaQuery()
//                            .eq(AppWxPayInfo::getMchId, m.merchantId)
//                            .last("limit 1").oneOpt();
//                    if (!appWxPayInfoOptional.isPresent()) {
//                        dingDingLogPushHandler.pushMessage("订单查不到商户号");
//                        continue;
//                    }
//                    AppWxPayInfo appWxPayInfo = appWxPayInfoOptional.get();
//                    String remark = appWxPayInfo.getRemark();
//                    String content = String.format("\n商户号：%s\n订单数：%d\n未支付数：%d\n失败率：%d%%\n备注：%s", m.merchantId, m.orderCount, m.failureCount, percent, remark);
//                    dingDingLogPushHandler.pushMessage("订单支付预警:\n" + content);
//                    // 标记下预警，等后面有新的充值回调，则表示服务正常
//                    RBucket<Long> wechatPayMonitorTag = redissonClient.getBucket(RedisKeys.WECHAT_PAY_MONITOR_TAG);
//                    wechatPayMonitorTag.set(SystemClock.now(), 30, TimeUnit.MINUTES);
//
//                    RBucket<Long> changeWxPayInfoTime = redissonClient.getBucket(RedisKeys.WECHAT_PAY_MONITOR_CHANGE_WX_PAY_INFO);
//                    //如果要切换商户号。
//                    if (!changeWxPayInfoTime.isExists()) {
//                        //如果不存在就切换商户号
//                        Optional<AppWxPayInfo> changePayInfo = wxPayInfoService.lambdaQuery()
//                                .ne(AppWxPayInfo::getMchId, m.merchantId)
//                                .eq(AppWxPayInfo::getStatus, 1)
//                                .eq(AppWxPayInfo::getAppId, appWxPayInfo.getAppId())
//                                .last("limit 1").oneOpt();
//                        if (changePayInfo.isPresent() && appWxPayInfoOptional.isPresent()) {
//                            boolean update = appInfoService.lambdaUpdate()
//                                    .eq(AppInfo::getWxPayInfoId, appWxPayInfoOptional.get().getId())
//                                    .set(AppInfo::getWxPayInfoId, changePayInfo.get().getId()).update();
//                            if (update) {
//                                changeWxPayInfoTime.set(SystemClock.now(), 1, TimeUnit.DAYS);
//                                dingDingLogPushHandler.pushMessage(String.format("自动切换商户号：%s为%s", appWxPayInfoOptional.get(), changePayInfo.get()));
//                            }
//                        }
//
//                    }
//                }
//            }
//
//
//        } catch (Exception e) {
//            log.error("[微信充值订单监控] 异常", e);
//        } finally {
//            log.info("[微信充值订单监控] end---");
//        }
//
//    }
//
//    /**
//     * 判断是否发生过微信支付预警，有则可以发送支付正常消息，并删除标记
//     */
//    public void wechatPayMonitor(ProductOrder productOrder) {
//        ioThreadPoolTaskExecutor.execute(() -> {
//            if (RechargeChannel.WECHAT.getValue() == productOrder.getRechargeChannel()) {
//                RLock tagLock = null;
//                try {
//                    RBucket<Long> wechatPayMonitorTag = redissonClient.getBucket(RedisKeys.WECHAT_PAY_MONITOR_TAG);
//                    if (wechatPayMonitorTag.isExists()) {
//                        tagLock = redissonClient.getLock(RedisKeys.WECHAT_PAY_MONITOR_TAG_LOCK);
//                        if (tagLock.tryLock()) {
//                            // 发送解除预警钉钉消息
//                            String merchantId = productOrder.getMerchantId();
//                            String content = String.format("\n商户号：%s\n监测到有新订单成功，支付正常，解除上次支付预警\n支付时间：\n%s", merchantId, DateUtil.formatDateTime(productOrder.getPayTime()));
//                            dingDingLogPushHandler.pushMessage("订单支付正常\n" + content);
//                            // 删除标记
//                            wechatPayMonitorTag.delete();
//                        }
//                    }
//                } finally {
//                    if (null != tagLock) {
//                        tagLock.unlock();
//                    }
//                }
//            }
//
//        });
//    }
//
//    @Data
//    private static class Monitor {
//        private String merchantId;
//        private int orderCount;
//        private int failureCount;
//    }
//}
