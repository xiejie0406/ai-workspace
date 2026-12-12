package com.ruoyi.paiflow.controller;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ApiKeyRecord;
import com.ruoyi.paiflow.service.ApiKeyService;
import com.ruoyi.system.service.ISysUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PublicApplicationControllerTest {
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    @Test void localOwnerContextIsRestoredEvenWhenRunIsRejected(){
        var keys=mock(ApiKeyService.class);var users=mock(ISysUserService.class);var details=mock(UserDetailsServiceImpl.class);var key=new ApiKeyRecord();key.setOwnerUserId(42L);when(keys.authenticate("token")).thenReturn(key);
        var user=new SysUser();user.setUserId(42L);user.setUserName("current-name");user.setStatus("0");user.setDelFlag("0");when(users.selectUserById(42L)).thenReturn(user);var login=new LoginUser(42L,1L,user,Set.of("paiflow:application:run"));when(details.createLoginUser(user)).thenReturn(login);
        var previous=SecurityContextHolder.getContext();doAnswer(call->{assertSame(login,SecurityContextHolder.getContext().getAuthentication().getPrincipal());throw new ServiceException("quota",429);}).when(keys).invoke(eq("token"),eq("app"),eq("request_123"),any(),eq(30));
        var controller=new PublicApplicationController(keys,new com.ruoyi.paiflow.service.PlatformExecutionIdentity(users,details));assertThrows(ServiceException.class,()->controller.invoke("app","token","request_123",JSONObject.of("input",new JSONObject(),"timeoutSeconds",30)));assertSame(previous,SecurityContextHolder.getContext());
    }
    @Test void disabledOwnerNeverGetsLoadedOrInvoked(){var keys=mock(ApiKeyService.class);var users=mock(ISysUserService.class);var details=mock(UserDetailsServiceImpl.class);var key=new ApiKeyRecord();key.setOwnerUserId(42L);when(keys.authenticate("token")).thenReturn(key);var user=new SysUser();user.setStatus("1");user.setDelFlag("0");when(users.selectUserById(42L)).thenReturn(user);assertThrows(ServiceException.class,()->new PublicApplicationController(keys,new com.ruoyi.paiflow.service.PlatformExecutionIdentity(users,details)).invoke("app","token","request_123",JSONObject.of("input",new JSONObject())));verifyNoInteractions(details);verify(keys,never()).invoke(anyString(),anyString(),anyString(),any(),anyInt());}
    @Test void usernameReuseCannotAuthenticateAnotherUserId(){var keys=mock(ApiKeyService.class);var users=mock(ISysUserService.class);var details=mock(UserDetailsServiceImpl.class);var key=new ApiKeyRecord();key.setOwnerUserId(42L);when(keys.authenticate("token")).thenReturn(key);var user=new SysUser();user.setUserId(42L);user.setUserName("reused");user.setStatus("0");user.setDelFlag("0");when(users.selectUserById(42L)).thenReturn(user);when(details.createLoginUser(user)).thenReturn(new LoginUser(99L,1L,user,Set.of()));assertThrows(ServiceException.class,()->new PublicApplicationController(keys,new com.ruoyi.paiflow.service.PlatformExecutionIdentity(users,details)).invoke("app","token","request_123",JSONObject.of("input",new JSONObject())));verify(keys,never()).invoke(anyString(),anyString(),anyString(),any(),anyInt());}
}
