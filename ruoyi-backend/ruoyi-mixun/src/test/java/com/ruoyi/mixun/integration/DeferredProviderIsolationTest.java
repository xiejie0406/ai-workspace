package com.ruoyi.mixun.integration;

import java.util.*;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.mixun.api.UserApi;
import com.ruoyi.mixun.config.log.DingDingLogPushHandler;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.util.UserInfoSecretUtil;
import com.ruoyi.mixun.util.baidu.BaiduAuditUtil;
import com.ruoyi.mixun.util.jiguangpushdemo.JiGuangPushService;
import com.ruoyi.mixun.vo.UserPasswordLoginParam;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeferredProviderIsolationTest {
    @SuppressWarnings({"rawtypes","unchecked"})
    private ApplicationContextRunner localApiContext(){
        ApplicationContextRunner runner=new ApplicationContextRunner().withUserConfiguration(UserApi.class,BaiduAuditUtil.class,UserInfoSecretUtil.class,JiGuangPushService.class,DingDingLogPushHandler.class,
            com.ruoyi.mixun.util.jiguangpushdemo.JiGuangPushConfig.class,com.ruoyi.mixun.chat.utils.jiguangpushdemo.JiGuangPushConfig.class,
            com.ruoyi.mixun.util.baidu.BaiduAuditConfig.class,com.ruoyi.mixun.util.baidu.ConfigProperties.class,com.ruoyi.mixun.chat.utils.baidu.BaiduAuditConfig.class,com.ruoyi.mixun.chat.utils.baidu.ConfigProperties.class,
            com.ruoyi.mixun.service.wechat.WxLoginService.class,com.ruoyi.mixun.util.tiktok.TikTokService.class,com.ruoyi.mixun.util.weixin.WxLoginV2.class,com.ruoyi.mixun.util.jiguang.JiGuangLogin.class,com.ruoyi.mixun.util.jiguang.JiGuangConfig.class)
            .withPropertyValues("mixun.enabled=true");
        Map<String,Object> coreMocks=new LinkedHashMap<>();
        coreMocks.put("coreOssUtil",mock(com.ruoyi.mixun.common.utils.oss.util.OssUtil.class));
        coreMocks.put("coreMiniAppInfoDao",mock(com.ruoyi.mixun.service.business.MiniAppInfoDao.class));
        coreMocks.put("coreAppInfoService",mock(com.ruoyi.mixun.service.business.AppInfoService.class));
        Set<Class<?>> registered=new HashSet<>(Set.of(BaiduAuditUtil.class,DingDingLogPushHandler.class,com.ruoyi.mixun.service.wechat.WxLoginService.class,com.ruoyi.mixun.util.tiktok.TikTokService.class,com.ruoyi.mixun.util.weixin.WxLoginV2.class,com.ruoyi.mixun.util.jiguang.JiGuangLogin.class));
        // 只替换核心业务持久服务，不注册任何Wx/Aip/JPush/IP供应商替身。
        for(var field:UserApi.class.getDeclaredFields()){
            var annotation=field.getAnnotation(Autowired.class);
            if(annotation!=null&&annotation.required()&&registered.add(field.getType()))coreMocks.put(field.getName(),mock((Class)field.getType()));
        }
        // 持久服务替身作为既有单例注册，不对mock类内部尚未使用的Mapper字段做真实装配。
        return runner.withInitializer(context->coreMocks.forEach((name,bean)->context.getBeanFactory().registerSingleton(name,bean)));
    }
    @Test void localPasswordLoginAssemblesAndAuthenticatesWithoutProviderBeans(){
        localApiContext().run(context->{
            assertNull(context.getStartupFailure());
            assertTrue(context.getBeansOfType(me.chanjar.weixin.mp.api.WxMpService.class).isEmpty());
            assertTrue(context.getBeansOfType(com.baidu.aip.contentcensor.AipContentCensor.class).isEmpty());
            assertTrue(context.getBeansOfType(cn.jpush.api.JPushClient.class).isEmpty());
            assertTrue(context.getBeansOfType(com.ruoyi.mixun.common.utils.ip.IpLocationUtil.class).isEmpty());
            var user=new User();user.setUid(21L);user.setPassword(SecurityUtils.encryptPassword("local-test-password"));
            when(context.getBean(IUserService.class).selectNormalUserByPassword("local-member")).thenReturn(user);
            when(context.getBean(UserTokenOperator.class).addUserToken(21L)).thenReturn("test-member-token");
            var param=new UserPasswordLoginParam();param.setMixunId("local-member");param.setPassword("local-test-password");
            var result=context.getBean(UserApi.class).loginByUserPassword(Map.of(),param);
            assertEquals(0,result.getCode());assertEquals("test-member-token",result.getData().getToken());
        });
    }
    @Test void deferredLoginEntriesRejectBeforeReadingParametersOrCallingProviders() throws Exception {
        var api=new UserApi();
        assertNotEquals(0,api.loginByMobile(Map.of(),null).getCode());
        assertNotEquals(0,api.loginByJiGuang(Map.of(),null).getCode());
        assertNotEquals(0,api.login(Map.of(),null).getCode());
        assertNotEquals(0,api.loginByWx(Map.of(),null).getCode());
        assertNotEquals(0,api.mpLogin(Map.of(),null).getCode());
        assertNotEquals(0,api.getUserMobile(null).getCode());
        assertNotEquals(0,api.wxUserInfoModify(null,Map.of()).getCode());
    }
    @Test void disabledAuditAndPushFailInsteadOfReturningApprovalOrDelivery(){
        assertThrows(CustomException.class,()->new BaiduAuditUtil().textCheck("test"));
        assertThrows(CustomException.class,()->new BaiduAuditUtil().textImg("test-image"));
        assertThrows(CustomException.class,()->new JiGuangPushService().sendPush(null));
    }
    @Test void absentDataKeyAllowsAssemblyButNeverReturnsPlaintextOrFabricatedDecryption(){
        new UserInfoSecretUtil().setKeySeed("");
        assertThrows(CustomException.class,()->UserInfoSecretUtil.encrypt("test-data"));
        assertThrows(CustomException.class,()->UserInfoSecretUtil.decrypt("test-ciphertext"));
    }
    @Test void actualUnconfiguredProviderWrappersNeverMakeNetworkCalls(){
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.service.wechat.WxLoginService().getSessionKey("test"));
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.util.tiktok.TikTokService().getSessionKey("test","test-app"));
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.util.weixin.WxLoginV2().getAccessToken(null,"test"));
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.util.jiguang.JiGuangLogin().loginTokenVerify("test","test"));
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.util.aliyun.CheckService().idCardUserNameCheck("test","test"));
        assertThrows(CustomException.class,()->new com.ruoyi.mixun.util.aliyun.CheckService().idCardMobileUserNameCheck("test","test","test"));
    }
    @Test void deferredIdentityAndSmsAuthenticationEntriesNeverReachPersistence() throws Exception {
        var api=new com.ruoyi.mixun.api.SecurityApi();
        assertNotEquals(0,api.realNameAuth(Map.of(),null).getCode());
        assertNotEquals(0,api.aliCloudFaceVerification(Map.of(),null).getCode());
        assertNotEquals(0,api.withdrawAuth(Map.of(),null).getCode());
        var ads=new com.ruoyi.mixun.api.AdApi();
        assertNotEquals(0,ads.adList().getCode());
        assertNotEquals(0,ads.adConnect().getCode());
    }
    @Test void realNameDefaultAndNonProdNeverWriteIdentityOrGrantRewards() throws Exception {
        var service=new com.ruoyi.mixun.service.business.impl.UserAuthInfoServiceImpl();
        var users=mock(com.ruoyi.mixun.service.business.IUserinfoService.class);var wallet=mock(com.ruoyi.mixun.service.business.IUserWalletBalanceService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service,"userinfoService",users);org.springframework.test.util.ReflectionTestUtils.setField(service,"userWalletBalanceService",wallet);
        assertThrows(CustomException.class,()->service.authByRealName(1L,"test","test","test"));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"realNameEnabled",true);org.springframework.test.util.ReflectionTestUtils.setField(service,"activeProfile","local");
        assertThrows(CustomException.class,()->service.authByRealName(1L,"test","test","test"));verifyNoInteractions(users,wallet);
    }
    @Test void localDiagnosticsNeverWriteRequestParametersOrSensitiveMessages(){
        var logger=(ch.qos.logback.classic.Logger)org.slf4j.LoggerFactory.getLogger(DingDingLogPushHandler.class);
        var captured=new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();captured.start();logger.addAppender(captured);
        try{
            var request=mock(jakarta.servlet.http.HttpServletRequest.class);when(request.getRequestURI()).thenReturn("/mixun/api/test");
            var handler=new DingDingLogPushHandler();handler.push(new IllegalStateException("synthetic-sensitive-marker"),request);handler.pushMessage("synthetic-sensitive-marker");
            verify(request,never()).getParameterMap();
            assertEquals(2,captured.list.size());assertTrue(captured.list.stream().noneMatch(event->event.getFormattedMessage().contains("synthetic-sensitive-marker")));
        }finally{logger.detachAppender(captured);captured.stop();}
    }
}
