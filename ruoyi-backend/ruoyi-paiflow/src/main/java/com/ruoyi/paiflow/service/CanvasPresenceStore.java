package com.ruoyi.paiflow.service;
import java.util.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 共享Redis短期在线心跳；不承担画布编辑锁、工作流版本或账号真相。 */
@Component @ConditionalOnProperty(prefix="paiflow",name={"enabled","canvas-presence.enabled"},havingValue="true")
public class CanvasPresenceStore {
 private final StringRedisTemplate redis;
 public CanvasPresenceStore(StringRedisTemplate redis){this.redis=redis;}
 static final String TOUCH="local now=tonumber(ARGV[2]); redis.call('ZREMRANGEBYSCORE',KEYS[1],'-inf',now-30000); redis.call('ZREMRANGEBYSCORE',KEYS[2],'-inf',now-30000); if not redis.call('ZSCORE',KEYS[1],ARGV[1]) and redis.call('ZCARD',KEYS[1])>=128 then return -1 end; if not redis.call('ZSCORE',KEYS[2],ARGV[1]) and redis.call('ZCARD',KEYS[2])>=8 then return -1 end; redis.call('ZADD',KEYS[1],now,ARGV[1]); redis.call('ZADD',KEYS[2],now,ARGV[1]); redis.call('EXPIRE',KEYS[1],60); redis.call('EXPIRE',KEYS[2],60); return redis.call('ZCARD',KEYS[1])";
 static final String COUNT="redis.call('ZREMRANGEBYSCORE',KEYS[1],'-inf',tonumber(ARGV[1])-30000); return redis.call('ZCARD',KEYS[1])";
 static final String REMOVE="redis.call('ZREM',KEYS[1],ARGV[1]); redis.call('ZREM',KEYS[2],ARGV[1]); return 1";
 static String flow(long space,String flow){return "paiflow:canvas:{presence}:flow:"+space+":"+DataRuntimeCatalog.sha(flow);}
 static String actor(long actor){return "paiflow:canvas:{presence}:actor:"+actor;}
 public long touch(long space,String flow,long actor,String connection){return call(TOUCH,List.of(flow(space,flow),actor(actor)),connection,Long.toString(System.currentTimeMillis()));}
 public long count(long space,String flow){return call(COUNT,List.of(flow(space,flow)),Long.toString(System.currentTimeMillis()));}
 public void remove(long space,String flow,long actor,String connection){call(REMOVE,List.of(flow(space,flow),actor(actor)),connection);}
 private long call(String lua,List<String> keys,String...args){try{Long value=redis.execute(new DefaultRedisScript<>(lua,Long.class),keys,(Object[])args);if(value==null)throw error("画布心跳不可用",503);if(value<0)throw error("画布在线连接超过预算",429);return value;}catch(com.ruoyi.common.exception.ServiceException failure){throw failure;}catch(RuntimeException failure){throw error("画布心跳暂不可用",503);}}
}
