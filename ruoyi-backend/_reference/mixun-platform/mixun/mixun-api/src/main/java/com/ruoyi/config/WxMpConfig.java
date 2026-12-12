package com.ruoyi.config;

import lombok.Data;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.api.impl.WxMpServiceImpl;
import me.chanjar.weixin.mp.config.WxMpConfigStorage;
import me.chanjar.weixin.mp.config.impl.WxMpRedissonConfigImpl;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
@ConfigurationProperties(prefix = "wx.mp")
public class WxMpConfig {

    //微信公众号appid
    private String appid;
    private String secret;
//    private String token;

    @Autowired
    private RedissonClient redissonClient;

    @Bean
    WxMpService wxMpService() {
        WxMpService wxMpService = new WxMpServiceImpl();
        wxMpService.setWxMpConfigStorage(getWxMpConfigStorage());
        return  wxMpService;
    }
    @Bean
    public WxMpConfigStorage getWxMpConfigStorage() {
        WxMpRedissonConfigImpl wxMpRedissonConfig = new WxMpRedissonConfigImpl(redissonClient, "wxgzh");
        wxMpRedissonConfig.setAppId(appid);
        wxMpRedissonConfig.setSecret(secret);
//        wxMpRedissonConfig.setToken(token);
        return wxMpRedissonConfig;

//        WxMpRedissonConfigImpl wxMpDefaultConfig = new WxMpInMemoryConfigStorage();
//        wxMpDefaultConfig.setAppId(appId);
//        wxMpDefaultConfig.setSecret(secret);
//        wxMpDefaultConfig.setToken(token);

//        return wxMpDefaultConfig;
    }
}
