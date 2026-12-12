package com.qipa.config;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.redisson.config.TransportMode;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
@ConfigurationProperties(prefix = "redisson")
@Data
@NoArgsConstructor
public class RedissonConfig {

    private String address;
    private String password;
    private String username;
    private int database;
    private int threads;
    private int nettyThreads;

    @Primary
    @Bean(value = "redissonClient", destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.setTransportMode(TransportMode.NIO);
        config.setThreads(threads);
        config.setNettyThreads(nettyThreads);
        config.setCodec(JsonJacksonCodec.INSTANCE);

        SingleServerConfig singleServerConfig = config.useSingleServer();
        singleServerConfig.setAddress(address);
        singleServerConfig.setDatabase(database);
        if (username != null && username.length() > 0) {
            singleServerConfig.setUsername(username);
        }
        if (password != null && password.length() > 0) {
            singleServerConfig.setPassword(password);
        }
        return Redisson.create(config);
    }

}
