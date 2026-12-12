package com.ruoyi.mixun.security;

import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.util.TokenUtil;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.security.UserTokenOperator")
@Slf4j
public class UserTokenOperator {

    private static final long TOKEN_EXPIRE_TIME_IN_SECOND = 3 * 24 * 60 * 60L;

    @Autowired
    private RedissonClient redissonClient;

    public String addUserToken(Long uidValue) {
        if(uidValue == null || uidValue <= 0) throw new IllegalArgumentException("会员编号无效");
        org.redisson.api.RLock lock=redissonClient.getLock("mixun:token-rotation:"+uidValue);
        try {
            if(!lock.tryLock(5,30,TimeUnit.SECONDS)) throw new IllegalStateException("登录处理中，请稍后重试");
            String token=TokenUtil.generateUserLoginToken(uidValue);
            RBucket<String> current=redissonClient.getBucket(TokenUtil.getLoginUidCacheKey(uidValue));
            String old=current.get();if(old!=null&&!old.isBlank())redissonClient.getBucket(TokenUtil.getTokenCacheKey(old)).delete();
            RBucket<Long> tokenBucket=redissonClient.getBucket(TokenUtil.getTokenCacheKey(token));
            tokenBucket.set(uidValue,TOKEN_EXPIRE_TIME_IN_SECOND,TimeUnit.SECONDS);
            current.set(token,TOKEN_EXPIRE_TIME_IN_SECOND,TimeUnit.SECONDS);
            return token;
        } catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IllegalStateException("登录等待中断",interrupted);}
        finally {if(lock.isHeldByCurrentThread())lock.unlock();}
    }


    public Long getUidByToken(String token) {
        if(token==null||token.isBlank()) return null;
        RBucket<Long> bucket=redissonClient.getBucket(TokenUtil.getTokenCacheKey(token));Long uid=bucket.get();
        if(uid==null)return null;
        RBucket<String> reverse=redissonClient.getBucket(TokenUtil.getLoginUidCacheKey(uid));
        return token.equals(reverse.get())?uid:null;
    }

    public void deleteUserToken(String token) {
        Long uid = getUidByToken(token);
        redissonClient.getBucket(RedisKeys.LOGIN_TOKEN_PREFIX + token).delete();
        redissonClient.getBucket(RedisKeys.LOGIN_UID_PREFIX + uid).delete();
    }

    public void deleteUserByUid(Long uid) {
        String loginUidCacheKey = TokenUtil.getLoginUidCacheKey(uid);
        RBucket<String> bucket = redissonClient.getBucket(loginUidCacheKey);
        String token = bucket.get();
        bucket.delete();
        redissonClient.getBucket(TokenUtil.getTokenCacheKey(token)).delete();
    }


    public Boolean renewUserToken(String token) {
        String loginTokenCacheKey = TokenUtil.getTokenCacheKey(token);
        RBucket<Long> loginTokenBucket = redissonClient.getBucket(loginTokenCacheKey);
        if (!loginTokenBucket.isExists()) {
            return false;
        }
        Long uid = loginTokenBucket.get();
        if(uid == null){
            return false;
        }
        String loginUidCacheKey = TokenUtil.getLoginUidCacheKey(uid);
        RBucket<String> loginUidBucket = redissonClient.getBucket(loginUidCacheKey);
        if (!loginUidBucket.isExists()) {
            return false;
        }

        loginTokenBucket.set(uid, TOKEN_EXPIRE_TIME_IN_SECOND, TimeUnit.SECONDS);
        loginUidBucket.set(token, TOKEN_EXPIRE_TIME_IN_SECOND, TimeUnit.SECONDS);
        return true;
    }

}
