package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.util.sms.impl.SmsServiceImpl;
import com.ruoyi.mixun.util.sms.provider.SmsProvider;
import org.junit.jupiter.api.Test;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class MixunSmsBoundaryTest {
    @Test void disabledSendingNeverCallsProviderOrWritesCode() {
        var service = new SmsServiceImpl();
        var provider = mock(SmsProvider.class);
        var redis = mock(RedissonClient.class);
        ReflectionTestUtils.setField(service, "smsProvider", provider);
        ReflectionTestUtils.setField(service, "redissonClient", redis);
        assertThrows(CustomException.class, () -> service.send("18888888801", 1));
        verifyNoInteractions(provider, redis);
    }

    @Test void historicalPhonePrefixDoesNotBypassMissingCode() {
        var service = new SmsServiceImpl();
        var redis = mock(RedissonClient.class);
        @SuppressWarnings("unchecked") RBucket<Object> bucket = mock(RBucket.class);
        when(redis.<Object>getBucket(anyString())).thenReturn(bucket);
        ReflectionTestUtils.setField(service, "redissonClient", redis);
        assertThrows(CustomException.class, () -> service.check("18888888801", "1234"));
        verify(bucket).get();
        verify(bucket, never()).delete();
    }

    @Test void wrongCodeFailsAndCorrectCodeIsConsumed() {
        var service = new SmsServiceImpl();
        var redis = mock(RedissonClient.class);
        @SuppressWarnings("unchecked") RBucket<Object> bucket = mock(RBucket.class);
        when(redis.<Object>getBucket(anyString())).thenReturn(bucket);
        when(bucket.get()).thenReturn("5731");
        ReflectionTestUtils.setField(service, "redissonClient", redis);
        assertFalse(service.check("18888888801", "0000"));
        verify(bucket, never()).delete();
        assertTrue(service.check("18888888801", "5731"));
        verify(bucket).delete();
    }
}
