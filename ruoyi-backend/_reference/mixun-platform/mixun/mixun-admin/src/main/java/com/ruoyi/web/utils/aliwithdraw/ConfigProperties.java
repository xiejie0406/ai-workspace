package com.ruoyi.web.utils.aliwithdraw;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "withdraw")
public class ConfigProperties {

    private String appId;
    private String privateKey;
    private String appCertPath;
    private String alipayPublicCertPath;
    private String rootCertPath;

}
