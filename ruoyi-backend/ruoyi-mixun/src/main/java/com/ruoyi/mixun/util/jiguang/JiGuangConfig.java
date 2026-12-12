package com.ruoyi.mixun.util.jiguang;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@com.ruoyi.mixun.integration.MixunEnabled

@Configuration
//@PropertySource("classpath:jiguang.properties")
@ConfigurationProperties(prefix = "jiguang")
@Data
public class JiGuangConfig {
    private String key;
    private String secret;
    private String privateKey;
}
