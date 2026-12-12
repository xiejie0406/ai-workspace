package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.api.SecurityApi;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.business.impl.UserAuthInfoServiceImpl;
import com.ruoyi.mixun.util.aliyun.CheckService;
import com.ruoyi.mixun.vo.business.RealNameAuthParam;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RealNameAuthCapabilitiesTest {
    @Test void providerAvailabilityOnlyReadsFlagsAndNeverPerformsVerification(){
        var provider=spy(new CheckService());assertFalse(provider.isRealNameProviderAvailable());
        ReflectionTestUtils.setField(provider,"realNameEnabled",true);assertFalse(provider.isRealNameProviderAvailable());
        ReflectionTestUtils.setField(provider,"appCode"," ");assertFalse(provider.isRealNameProviderAvailable());
        ReflectionTestUtils.setField(provider,"appCode","fixture-not-a-secret");assertTrue(provider.isRealNameProviderAvailable());
        ReflectionTestUtils.setField(provider,"realNameEnabled",false);assertFalse(provider.isRealNameProviderAvailable());
        // 此方法没有网络调用，也没有使用姓名、证件号或手机号输入。
    }
    @Test void serviceRequiresExistingSwitchStrictProdAndConfiguredProvider(){
        var service=new UserAuthInfoServiceImpl();var provider=mock(CheckService.class);
        ReflectionTestUtils.setField(service,"checkService",provider);assertFalse(service.isRealNameAuthAvailable());
        ReflectionTestUtils.setField(service,"realNameEnabled",true);
        for(String profile:new String[]{"","local","dev","unknown","prod,local"}){
            ReflectionTestUtils.setField(service,"activeProfile",profile);assertFalse(service.isRealNameAuthAvailable());
        }
        verifyNoInteractions(provider);ReflectionTestUtils.setField(service,"activeProfile","prod");assertFalse(service.isRealNameAuthAvailable());
        when(provider.isRealNameProviderAvailable()).thenReturn(true);assertTrue(service.isRealNameAuthAvailable());
        ReflectionTestUtils.setField(service,"realNameEnabled",false);assertFalse(service.isRealNameAuthAvailable());
    }
    @Test void capabilityIsMemberOnlyAndReturnsOnlyBooleanAndNotice() throws Exception {
        var api=new SecurityApi();var users=mock(IUserService.class);var auth=mock(UserAuthInfoService.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userAuthInfoService",auth);
        var missingToken=assertThrows(NullPointerException.class,()->api.authCapabilities(Map.of()));
        assertEquals("请先登录",missingToken.getMessage());
        assertNotEquals(0,api.authCapabilities(Map.of("x-app-token","unknown")).getCode());verifyNoInteractions(auth);
        when(users.getUidByToken("fixture")).thenReturn(4363L);
        var response=api.authCapabilities(Map.of("x-app-token","fixture"));assertEquals(0,response.getCode());
        assertEquals(Map.of("realNameAuthAvailable",false,"notice","实名认证暂未启用，当前不收集姓名和身份证信息"),response.getData());verifyNoInteractions(auth);
        ReflectionTestUtils.setField(api,"realNameEnabled",true);assertEquals(false,api.authCapabilities(Map.of("x-app-token","fixture")).getData().get("realNameAuthAvailable"));
        when(auth.isRealNameAuthAvailable()).thenReturn(true);var available=api.authCapabilities(Map.of("x-app-token","fixture")).getData();
        assertEquals(true,available.get("realNameAuthAvailable"));assertEquals(2,available.size());
        assertNotEquals(0,new SecurityApi().realNameAuth(Map.of(),new RealNameAuthParam()).getCode());
        verify(auth,never()).authByRealName(any(),any(),any(),any());
    }
}
