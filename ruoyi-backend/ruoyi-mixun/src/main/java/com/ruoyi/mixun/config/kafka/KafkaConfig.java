package com.ruoyi.mixun.config.kafka;
/** 仅保留旧事件主题的稳定标识，不注册Kafka设施。 */
public final class KafkaConfig {
 public static final String TOPIC_CHANNEL_EVENT_TRACKING="topic_channel_event_tracking";
 public static final String TOPIC_CHANNEL_ONLINE_STATUS="topic_channel_online_status";
 public static final String TOPIC_CHANNEL_START_APP_OR_RECHARGE="topic_channel_start_app_or_recharge";
 public static final String TOPIC_CHANNEL_USER_AUTH="topic_channel_user_auth";
 public static final String TOPIC_CHANNEL_USER_FOLLOW="topic_channel_user_follow";
 public static final String TOPIC_CHANNEL_USER_LOGIN="topic_channel_user_login";
 public static final String TOPIC_CHANNEL_USER_RECHARGE="topic_channel_user_recharge";
 public static final String TOPIC_CHANNEL_USER_REGISTER="topic_channel_user_register";
 public static final String TOPIC_CHANNEL_USER_WITHDRAW="topic_channel_user_withdraw";
}
