package com.qipa;

import com.qipa.netty.NettyMainConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching //开启缓存
@ConfigurationPropertiesScan
@MapperScan("com.qipa.mapper")
@SpringBootApplication(scanBasePackages = {"com.qipa"})
@EnableAutoConfiguration(exclude = {
        org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
public class NettyApplication implements CommandLineRunner {

    @Autowired
    NettyMainConfig mainServer;

    public static void main(String[] args) throws Exception {
        SpringApplication.run(NettyApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        mainServer.restart();
    }


    /*@Override
    public void run(String... args) throws Exception {
        new Thread(){
            @Override
            public void run() {
                try {
                    mainServer.start();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
    }*/
}
