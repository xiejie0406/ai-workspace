package com.ruoyi;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;


@EnableScheduling
//@EnableDiscoveryClient
@ConfigurationPropertiesScan
//@MapperScan("com.ruoyi.mapper,com.ruoyi.system.mapper")
@MapperScan({"com.ruoyi.mapper","com.ruoyi.system.mapper"})
@EnableTransactionManagement(proxyTargetClass = true)
//@EnableFeignClients(basePackages = {"com.ruoyi.feignclient"})
@SpringBootApplication(exclude = {SecurityAutoConfiguration.class})
public class ApiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.
                run(ApiServiceApplication.class, args);
    }

}
