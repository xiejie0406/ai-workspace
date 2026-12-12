//package com.ruoyi.config;
//
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.scheduling.annotation.EnableAsync;
//import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
//
//import java.util.concurrent.Executor;
//
//@Configuration
//@EnableAsync
//public class AsyncConfig {
//
//    @Bean(name = "taskExecutor")
//    public Executor taskExecutor() {
//        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
//        // 核心线程数
//        executor.setCorePoolSize(10);
//        // 最大线程数
//        executor.setMaxPoolSize(50);
//        // 队列容量
//        executor.setQueueCapacity(100);
//        // 线程名的前缀
//        executor.setThreadNamePrefix("Async-");
//        // 当线程池到达max size时的处理策略
//        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
//        // 初始化线程池
//        executor.initialize();
//        return executor;
//    }
//}
