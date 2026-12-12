package com.ruoyi.util.alipay;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
//@PropertySource("classpath:alipay.properties")
@ConfigurationProperties(prefix = "aliface")
@Data
public class AliFaceConfig {
    private String accessKeyId;
    private String accessKeySecret;

}
