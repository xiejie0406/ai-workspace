package com.ruoyi.mixun.integration;
import java.util.concurrent.TimeUnit;
import org.redisson.api.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.util.TokenUtil;
import com.ruoyi.mixun.common.constant.RedisKeys;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
class UserTokenLifecycleTest {
    @Test void issuingTokenSetsFiniteTtlOnBothMappings() throws Exception {
        RedissonClient redis=mock(RedissonClient.class);RLock lock=mock(RLock.class);RBucket<Long> forward=mock(RBucket.class);RBucket<String> reverse=mock(RBucket.class);
        when(redis.getLock(anyString())).thenReturn(lock);when(lock.tryLock(5,30,TimeUnit.SECONDS)).thenReturn(true);when(lock.isHeldByCurrentThread()).thenReturn(true);when(redis.<Long>getBucket(startsWith(RedisKeys.LOGIN_TOKEN_PREFIX))).thenReturn(forward);when(redis.<String>getBucket(TokenUtil.getLoginUidCacheKey(1L))).thenReturn(reverse);
        UserTokenOperator tokens=new UserTokenOperator();ReflectionTestUtils.setField(tokens,"redissonClient",redis);String value=tokens.addUserToken(1L);
        assertTrue(value.length()>=40);verify(forward).set(1L,259200,TimeUnit.SECONDS);verify(reverse).set(value,259200,TimeUnit.SECONDS);verify(lock).unlock();
    }
    @Test void residualOldTokenCannotAuthenticateAfterReverseMappingRotates(){
        RedissonClient redis=mock(RedissonClient.class);RBucket<Long> forward=mock(RBucket.class);RBucket<String> reverse=mock(RBucket.class);when(redis.<Long>getBucket(TokenUtil.getTokenCacheKey("old-test-token"))).thenReturn(forward);when(forward.get()).thenReturn(1L);when(redis.<String>getBucket(TokenUtil.getLoginUidCacheKey(1L))).thenReturn(reverse);when(reverse.get()).thenReturn("new-test-token");UserTokenOperator tokens=new UserTokenOperator();ReflectionTestUtils.setField(tokens,"redissonClient",redis);assertNull(tokens.getUidByToken("old-test-token"));
    }
}
