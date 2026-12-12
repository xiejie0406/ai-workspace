package com.ruoyi.config;

import com.google.common.collect.Maps;
import org.redisson.api.RedissonClient;
import org.redisson.spring.cache.CacheConfig;
import org.redisson.spring.cache.RedissonSpringCacheManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@EnableCaching
public class CacheConfiguration {

    @Autowired
    @Qualifier("redissonClient")
    private RedissonClient redissonClient;

    @Bean
    public CacheManager cacheManager() {
        Map<String, CacheConfig> config = Maps.newHashMap();

        config.put("users", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));
        config.put("users_ext_info", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));

        config.put("users_permission", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));

        config.put("user_app_ver", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));

        config.put("app_dictionary", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));

        config.put("private_question", new CacheConfig(30 * 60 * 1000L, 15 * 60 * 1000L));

        return new RedissonSpringCacheManager(redissonClient, config);
    }

}
