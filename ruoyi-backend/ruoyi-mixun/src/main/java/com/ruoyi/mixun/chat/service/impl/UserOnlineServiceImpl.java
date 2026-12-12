package com.ruoyi.mixun.chat.service.impl;

import com.ruoyi.mixun.chat.constant.RedisKeys;
import com.ruoyi.mixun.chat.utils.RedisUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.chat.service.impl.UserOnlineServiceImpl")
public class UserOnlineServiceImpl {

    @Autowired
    private RedisUtils redisUtils;


    public void userOnline(Long uid) {
        long timestamp = System.currentTimeMillis();
        Double lastOnlineTime = redisUtils.score(RedisKeys.USER_ONLINE_ZSET, uid);
        if (Objects.nonNull(lastOnlineTime)) {
            if (timestamp > lastOnlineTime) {
                //更新
                redisUtils.add(RedisKeys.USER_ONLINE_ZSET, uid, timestamp);
            }
        } else {
            //添加
            redisUtils.add(RedisKeys.USER_ONLINE_ZSET, uid, timestamp);
        }
    }


    public void userOffline(Long uid) {
        redisUtils.removeZset(RedisKeys.USER_ONLINE_ZSET, uid);
    }

    public Boolean isOnline(Long uid){
        Double lastOnlineTime = redisUtils.score(RedisKeys.USER_ONLINE_ZSET, uid);
        return Objects.nonNull(lastOnlineTime);
    }

}
