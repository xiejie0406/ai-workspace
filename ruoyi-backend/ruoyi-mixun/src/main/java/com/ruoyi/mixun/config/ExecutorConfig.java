package com.ruoyi.mixun.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import com.ruoyi.mixun.integration.MixunEnabled;
/** 100人以内单进程使用有界工作池；不替换平台默认执行器。 */
@Configuration("mixun.executorConfiguration") @MixunEnabled
public class ExecutorConfig {
 @Bean("mixunTaskExecutor") public ThreadPoolTaskExecutor tasks(){return pool(2,4,"mixun-task-");}
 @Bean("mixunIoExecutor") public ThreadPoolTaskExecutor io(){return pool(2,8,"mixun-io-");}
 @Bean("mixunUserExecutor") public ThreadPoolTaskExecutor users(){return pool(1,1,"mixun-user-");}
 private ThreadPoolTaskExecutor pool(int core,int max,String name){ThreadPoolTaskExecutor pool=new ThreadPoolTaskExecutor();pool.setCorePoolSize(core);pool.setMaxPoolSize(max);pool.setQueueCapacity(100);pool.setThreadNamePrefix(name);pool.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());pool.initialize();return pool;}
}
