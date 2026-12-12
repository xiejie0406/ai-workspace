package com.yupi.yuaiagent.demo.config;



import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.springframework.context.annotation.Bean;

import org.springframework.context.annotation.Configuration;

import org.springframework.web.client.RestTemplate;



import java.time.Duration;



/**

 * Demo 模块配置类

 *

 * 提供 Demo 接口需要的公共 Bean

 *

 * @author yupi

 */

@org.springframework.context.annotation.Lazy
@Configuration
public class DemoConfig {



    /**

     * RestTemplate 配置

     *

     * 用于 Demo 接口内部调用其他 HTTP 接口

     * 设置较长的超时时间，因为 AI 接口响应可能较慢

     */

    @Bean

    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(120));
        return new RestTemplate(factory);
    }

}

