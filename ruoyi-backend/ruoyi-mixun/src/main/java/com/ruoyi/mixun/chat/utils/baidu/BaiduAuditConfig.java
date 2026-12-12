package com.ruoyi.mixun.chat.utils.baidu;


import com.baidu.aip.contentcensor.AipContentCensor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@com.ruoyi.mixun.integration.MixunEnabled
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="mixun.integrations", name="baidu-audit-enabled", havingValue="true")

@Configuration("com.ruoyi.mixun.chat.utils.baidu.BaiduAuditConfig")
public class BaiduAuditConfig {

    @Autowired
    ConfigProperties configProperties;


    @Bean(name="com.ruoyi.mixun.chat.utils.baidu.baiduAudit", defaultCandidate=false)
    public AipContentCensor baiduAudit() {
        if (org.apache.commons.lang3.StringUtils.isAnyBlank(configProperties.getAppId(), configProperties.getApiKey(), configProperties.getSecretKey())) throw new IllegalStateException("百度审核配置不完整");
        // 初始化一个AipContentCensor
        AipContentCensor client = new AipContentCensor(configProperties.getAppId(),
                configProperties.getApiKey(), configProperties.getSecretKey());
        return client;
    }

}
