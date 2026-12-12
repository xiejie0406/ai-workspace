package com.ruoyi.mixun.integration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
/** 只复用平台现有Redis连接设置，不启动、初始化或复制基础服务。 */
@Configuration("mixun.redisConfiguration") @MixunEnabled
public class MixunRedisConfiguration {
    @Bean(name="mixunRedissonClient",destroyMethod="shutdown")
    RedissonClient redisson(RedisConnectionFactory shared){
        if(!(shared instanceof LettuceConnectionFactory lettuce) || lettuce.getStandaloneConfiguration()==null) throw new IllegalStateException("当前密询单机适配需要平台现有Standalone Redis配置");
        Config config=new Config();
        var server=config.useSingleServer().setAddress((lettuce.getClientConfiguration().isUseSsl()?"rediss://":"redis://")+lettuce.getHostName()+":"+lettuce.getPort()).setDatabase(lettuce.getDatabase());
        var standalone=lettuce.getStandaloneConfiguration();
        if(standalone.getUsername()!=null)server.setUsername(standalone.getUsername());
        if(standalone.getPassword().isPresent())server.setPassword(new String(standalone.getPassword().get()));
        server.setConnectionMinimumIdleSize(1).setConnectionPoolSize(8).setSubscriptionConnectionMinimumIdleSize(1).setSubscriptionConnectionPoolSize(4);
        return Redisson.create(config);
    }
}
