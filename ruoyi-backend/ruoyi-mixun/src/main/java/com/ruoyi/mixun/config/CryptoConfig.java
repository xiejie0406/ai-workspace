package com.ruoyi.mixun.config;

import com.ruoyi.mixun.security.Crypto;
import com.ruoyi.mixun.util.crypto.AESCrypto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@com.ruoyi.mixun.integration.MixunEnabled

@Configuration
public class CryptoConfig {

    @Bean
    public Crypto crypto() {
        return new AESCrypto();
    }

}
