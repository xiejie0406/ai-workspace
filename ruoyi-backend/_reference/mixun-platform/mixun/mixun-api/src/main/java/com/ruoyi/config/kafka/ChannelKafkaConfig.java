package com.ruoyi.config.kafka;

import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 渠道kafka配置
 */
@Configuration
@ConfigurationProperties(prefix = "kafka-channel")
public class ChannelKafkaConfig {

    @Value("${spring.kafka-channel.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka-channel.producer.key-serializer}")
    private String producerKeySerializer;
    @Value("${spring.kafka-channel.producer.value-serializer}")
    private String producerValueSerializer;
    @Value("${spring.kafka-channel.producer.properties.linger.ms}")
    private Long lingerMs;
    @Value("${spring.kafka-channel.producer.retries}")
    private Integer retries;
    @Value("${spring.kafka-channel.properties.sasl.jaas.config}")
    private String saslJaasConfig;
    @Value("${spring.kafka-channel.properties.security.protocol}")
    private String securityProtocol;
    @Value("${spring.kafka-channel.properties.sasl.mechanism}")
    private String saslMechanism;

    @Bean(value = "channelKafkaTemplate")
    public KafkaTemplate<String, String> kafkaTemplate() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, producerKeySerializer);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, producerValueSerializer);
        props.put(ProducerConfig.LINGER_MS_CONFIG, lingerMs);
        props.put(ProducerConfig.RETRIES_CONFIG, retries);
        props.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, securityProtocol);
        props.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
        props.put("sasl.jaas.config", saslJaasConfig);

        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));
    }

}
