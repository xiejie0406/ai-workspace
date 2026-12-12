package com.ruoyi.config.kafka;

import org.springframework.context.annotation.Configuration;

/**
 * 在一起的kafka
 * 外部业务队列用Kafka
 */
@Configuration
public class KafkaConfig {

    /**
     * 监听用户上线
     **/
    public static final String USER_ONLINE_STATUS = "rongcloud_online_status";
    /**
     * 审核-->推送到审核中心
     **/
    public static final String VERIFY_CENTER = "verify_center";


    /**
     * 短信发送
     */
    public static final String SEND_SMS_KEFU = "send_sms_kefu";
    /**
     * 男用户上线-->推送到在一起
     */
    public static final String TOPIC_EXT_USER_ONLINE_NOTIFY = "ext_user_online_notify";
    /**
     * 送礼-->推送到审核中心
     */
    public static final String TOPIC_GIFT_SEND = "gift_send";

    /**
     * 启动APP
     */
    public static final String TOPIC_CHANNEL_START_APP = "channel_start_app";

    public static final String TOPIC_CHANNEL_START_APP_OR_RECHARGE = "1";

    public static final String TOPIC_CHANNEL_EVENT_TRACKING = "channel_event_tracking";
    /**
     * 注册
     */
    public static final String TOPIC_CHANNEL_USER_REGISTER = "mixun_toufang";

    /**
     * 登录
     */
    public static final String TOPIC_CHANNEL_USER_LOGIN = "channel_user_login";
    /**
     * 上下线
     */
    public static final String TOPIC_CHANNEL_ONLINE_STATUS = "channel_online_status";
    /**
     * 充值及到账
     */
    public static final String TOPIC_CHANNEL_USER_RECHARGE = "channel_user_recharge";

    public static final String TOPIC_CHANNEL_USER_WITHDRAW = "channel_user_withdraw";
    public static final String TOPIC_CHANNEL_USER_AUTH = "channel_user_auth_name";
    public static final String TOPIC_CHANNEL_USER_FOLLOW = "channel_user_follow";

    public static final String TOPIC_CHANNEL_AD_FEEDBACK = "usr_tag";
    public static final String TOPIC_CHANNEL_AD_CLICK = "ad_product";
//
//    @Value("${spring.kafka.bootstrap-servers}")
//    private String bootstrapServers;
//    @Value("${spring.kafka.producer.key-serializer}")
//    private String producerKeySerializer;
//    @Value("${spring.kafka.producer.value-serializer}")
//    private String producerValueSerializer;
//    @Value("${spring.kafka.producer.properties.linger.ms}")
//    private Long lingerMs;
//    @Value("${spring.kafka.producer.retries}")
//    private Integer retries;
//
//    @Bean(value = "kafkaExtTemplate")
//    public KafkaTemplate<String, String> kafkaTemplate() {
//        return new KafkaTemplate<>(producerFactory());
//    }
//
//    @Bean
//    public ProducerFactory<String, String> producerFactory() {
//        return new DefaultKafkaProducerFactory<>(producerConfigs());
//    }
//
//    public Map<String, Object> producerConfigs() {
//        Map<String, Object> props = new HashMap<>();
//        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
//        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, producerKeySerializer);
//        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, producerValueSerializer);
//        props.put(ProducerConfig.LINGER_MS_CONFIG, lingerMs);
//        props.put(ProducerConfig.RETRIES_CONFIG, retries);
//        return props;
//    }
}
