package com.ruoyi.config;

import com.google.common.collect.ImmutableMap;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 内部业务队列用Rabbit
 */
@EnableRabbit
@Configuration
public class RabbitConfig {


    public static final String PREFIX = "meet_chat_";

    /**发布视频动态时**/
    public static final String FEED_AUDIT_QUEUE = PREFIX + "feed_audit";
    public static final String ADMIN_RONGCLOUD_QUEUE = PREFIX + "admin_rongcloud_notice";

    public static final String WITHDRAWAL_RETRY_QUEUE = PREFIX + "withdrawal_retry_queue";
    /**
     * 扣除收益
     */
    public static final String ADMIN_CUT_SETTLE_REVENUE_QUEUE = PREFIX + "admin_cut_settle_revenue_notice";
    /**上报消息，异步队列扣费**/
    public static final String MESSAGE_SYNC_QUEUE = PREFIX + "message_sync";
    /**支付宝等第三方充值到账通知过来，异步队列去处理，给充值用户发送充值成功融云系统通知**/
    public static final String RECHARGE_NOTIFY_QUEUE = PREFIX + "recharge_notify";
    /**各种审核，异步队列，去发融云消息**/
    public static final String AUDIT_NOTIFY_QUEUE = PREFIX + "audit_notify";
    /**关注：异步队列，去发融云消息**/
    public static final String FOLLOW_MSG_QUEUE = PREFIX + "follow_msg";
    /**用户投诉：发送融云消息**/
    public static final String COMPLAIN_NOTIFY_QUEUE = PREFIX + "complain_notify";
    /**首页视频播放情况埋点**/
    public static final String LURK_FEED_PLAY_QUEUE = PREFIX + "lurk_feed_play";
    /**匹配假呼队列**/
    public static final String MATCH_USER_CALL_QUEUE = PREFIX + "match_user_call_queue";
    /**见面聊匹配假呼队列**/
    public static final String MATCH_MEET_USER_CALL_QUEUE = PREFIX + "match_meet_user_call_queue";
    /**处罚用户**/
    public static final String PUNISH_USER_CALL_QUEUE = PREFIX + "punish_user_call_queue";
    /**在线男定时推送队列**/
    public static final String TOPIC_EXT_USER_ONLINE_NOTIFY = PREFIX + "ext_user_online_notify";


    /**
     * 用户注册处理队列
     **/
    public static final String USER_REGISTER_QUEUE = PREFIX + "user_register_queue";


    /** 用户收益监控 */
    public static final String USER_REVENUE_MONITOR_QUEUE = PREFIX + "user_revenue_monitor_queue";


    @Bean
    public Queue userRegisterQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(USER_REGISTER_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue adminRongcloudQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(ADMIN_RONGCLOUD_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue withdrawalRetryQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(WITHDRAWAL_RETRY_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue momentsAuditQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(FEED_AUDIT_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue messageSyncQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(MESSAGE_SYNC_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue rechargeNotifyQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(RECHARGE_NOTIFY_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue auditNotifyQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(AUDIT_NOTIFY_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue followMsgQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(FOLLOW_MSG_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue complainNotifyQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(COMPLAIN_NOTIFY_QUEUE, true, false, false, args);
    }


    @Bean
    public Queue lurkFeedPlayQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(LURK_FEED_PLAY_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue matchUserCallQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(MATCH_USER_CALL_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue matchMeetUserCallQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(MATCH_MEET_USER_CALL_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue punishUserCallQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(PUNISH_USER_CALL_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue maleOnlinePushExtQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(TOPIC_EXT_USER_ONLINE_NOTIFY, true, false, false, args);
    }

    @Bean
    public Queue adminCutSettleRevenueQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(ADMIN_CUT_SETTLE_REVENUE_QUEUE, true, false, false, args);
    }
    @Bean
    public Queue userRevenueMonitorQueue() {
        ImmutableMap<String, Object> args = ImmutableMap.of("x-queue-mode", "lazy");
        return new Queue(USER_REVENUE_MONITOR_QUEUE, true, false, false, args);
    }

}
