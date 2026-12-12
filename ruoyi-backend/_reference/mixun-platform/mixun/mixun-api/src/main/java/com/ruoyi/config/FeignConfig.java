package com.ruoyi.config;

import com.ruoyi.common.FeignLogger;
import feign.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {

    /**
     * FeignClient 日志配置
     * @return
     */
    @Bean
    Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }


    @Bean
    Logger FeignLog(){
        return new FeignLogger();
    }

}
