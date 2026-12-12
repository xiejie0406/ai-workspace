package com.ruoyi.mixun.chat.utils.baidu;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@com.ruoyi.mixun.integration.MixunEnabled
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="mixun.integrations", name="baidu-audit-enabled", havingValue="true")
@Configuration("com.ruoyi.mixun.chat.utils.baidu.ConfigProperties")
@ConfigurationProperties(prefix = "baidu.audit")
public class ConfigProperties {

    private String appId;
    private String apiKey;
    private String secretKey;

}
