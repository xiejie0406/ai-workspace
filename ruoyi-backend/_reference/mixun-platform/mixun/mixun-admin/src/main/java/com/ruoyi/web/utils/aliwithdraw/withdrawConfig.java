package com.ruoyi.web.utils.aliwithdraw;



import com.alipay.api.AlipayConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class withdrawConfig {

    @Autowired
    ConfigProperties configProperties;

    @Bean
    public AlipayConfig getAlipayConfig() {
        String privateKey  = configProperties.getPrivateKey();
        AlipayConfig alipayConfig = new AlipayConfig();
        alipayConfig.setPrivateKey(privateKey);
        alipayConfig.setServerUrl("https://openapi.alipay.com/gateway.do");
        alipayConfig.setAppId(configProperties.getAppId());
        alipayConfig.setCharset("UTF-8");
        alipayConfig.setSignType("RSA2");
        alipayConfig.setFormat("json");
        alipayConfig.setAppCertPath(configProperties.getAppCertPath());
        alipayConfig.setAlipayPublicCertPath(configProperties.getAlipayPublicCertPath());
        alipayConfig.setRootCertPath(configProperties.getRootCertPath());
        return alipayConfig;
    }

}
