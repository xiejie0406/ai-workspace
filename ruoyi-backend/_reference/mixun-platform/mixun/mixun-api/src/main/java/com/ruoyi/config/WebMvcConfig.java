package com.ruoyi.config;

import com.ruoyi.security.TokenInterceptor;
import com.google.common.collect.Lists;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableAsync
//@ConditionalOnClass(SpringfoxWebMvcConfiguration.class)
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private TokenInterceptor tokenInterceptor;
    @Autowired
    private GlobalHttpResponseInterceptor globalHttpResponseInterceptor;
    @Autowired
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 解决 swagger-ui.html 404报错
         registry.addResourceHandler("/swagger-ui.html").addResourceLocations("classpath:/META-INF/resources/");

        // 解决 swagger-bootstrap-ui 在SpringBoot中访问doc.html报404错误的办法
         registry.addResourceHandler("doc.html").addResourceLocations("classpath:/META-INF/resources/");
         registry.addResourceHandler("/webjars/**").addResourceLocations("classpath:/META-INF/resources/webjars/");
    }

    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        configurer.setTaskExecutor(threadPoolTaskExecutor);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        List<String> excludePathPatterns = Lists.newArrayList();

        // knife4j
        excludePathPatterns.add("/doc.html");
        excludePathPatterns.add("/webjars/**");
        excludePathPatterns.add("/swagger-resources");
        excludePathPatterns.add("/service-worker.js");
        excludePathPatterns.add("/*/api-docs");

        // system
        excludePathPatterns.add("/v1/api/activity/**"); // 广告相关
        excludePathPatterns.add("/v1/api/app/**"); // app配置下发、升级检测等
        excludePathPatterns.add("/v1/api/sms/**"); // 短信验证码
        excludePathPatterns.add("/v1/api/user/login"); // 手机号登录
        excludePathPatterns.add("/v1/api/user/wxlogin"); // 微信登录
        excludePathPatterns.add("/v1/api/user/jvlogin"); // 极光认证登录
        excludePathPatterns.add("/v1/api/user/mpLogin"); // 公众号登录
        excludePathPatterns.add("/v1/api/user/tiktokLogin"); // 抖音登录
        excludePathPatterns.add("/rongcloud/onlineStatus"); // 融云在线状态回调
        excludePathPatterns.add("/rongcloud/stateReceive"); // 融云房间状态同步
        excludePathPatterns.add("/v1/api/stat/log"); // 日志记录
        // excludePathPatterns.add("/v1/api/wallet/settle/daily"); // 临时结算接口
        excludePathPatterns.add("/v1/api/wallet/revenue/compensate"); // 收益补偿
        excludePathPatterns.add("/v1/api/wallet/crystal/allowance"); // 水晶补偿
//        excludePathPatterns.add("/v1/api/user/level/fix"); // 计算用户等级
        excludePathPatterns.add("/v1/api/message/sync/internal"); // 内部消息同步

        excludePathPatterns.add("/v1/api/visit/notify/flag/set"); //
        excludePathPatterns.add("/v1/api/visit/notify/flag/remove"); //

        // 第三方推广监控
        excludePathPatterns.add("/v1/api/toutiao/monitor"); // 头条监控
        excludePathPatterns.add("/v1/api/kuaishou/monitor"); // 快手监控

        // 支付回调配置
        excludePathPatterns.add("/ipaynow/callback"); // 现在支付回调
        excludePathPatterns.add("/alipay/callback"); // 支付宝回调
        excludePathPatterns.add("/wxpay/callback"); // 微信支付回调
        excludePathPatterns.add("/tiktokPay/callback"); // 抖音支付回调
        excludePathPatterns.add("/yunzhanghu/callback"); // 云账户
        excludePathPatterns.add("/tianjinyunzhanghu/callback"); // 云账户
        excludePathPatterns.add("/dalong/callback"); // 云账户
        excludePathPatterns.add("/ums/callback");

        //检查服务状态
        excludePathPatterns.add("/v1/api/check");

        //审核回调
        excludePathPatterns.add("/serv/verify/**");
        //提供给外部接口
        excludePathPatterns.add("/serv/foreign/**");

        // 监控api
        excludePathPatterns.add("/v1/api/mon/**");
        excludePathPatterns.add("/v1/api/h5/**");

        excludePathPatterns.add("/v1/api/debug/error");

//        excludePathPatterns.add("/v1/api/app/job/invite-reward/do");

        registry.addInterceptor(tokenInterceptor).excludePathPatterns(excludePathPatterns);

        // 全局返回header处理
        registry.addInterceptor(globalHttpResponseInterceptor);
    }

//    @Bean
//    public HttpMessageConverters fastJsonHttpMessageConverters() {
//        //1、定义一个convert转换消息的对象
//        FastJsonHttpMessageConverter fastConverter = new FastJsonHttpMessageConverter();
//
//        //2、添加fastjson的配置信息
//        FastJsonConfig fastJsonConfig = new FastJsonConfig();
//        fastJsonConfig.setSerializerFeatures(SerializerFeature.PrettyFormat);
////        fastJsonConfig.setSerializerFeatures(SerializerFeature.WriteMapNullValue, SerializerFeature
////        .WriteNullListAsEmpty);
//
//        //3、在convert中添加配置信息
//        fastConverter.setFastJsonConfig(fastJsonConfig);
//
//        //4、将convert添加到converters中
//        return new HttpMessageConverters(fastConverter);
//    }


    /**
     * 允许跨域调用的过滤器
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        //允许跨越发送cookie
        config.setAllowCredentials(true);
        //允许所有域名进行跨域调用 SpringBoot2.4.4下低版本使用.allowedOrigins("*")
        config.addAllowedOriginPattern("*");
        //放行全部原始头信息
        config.addAllowedHeader("*");
        //允许所有请求方法跨域调用
        config.addAllowedMethod("*");
        config.setMaxAge(36000L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

}
