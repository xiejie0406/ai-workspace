package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import org.junit.jupiter.api.*;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
/** 真实平台菜单/账号/空间与工作流Mapper；只Mock共享Redis会话/在线计数，不访问真实Redis。 */
class CanvasPresenceTest extends StaticQuestionAnswerTestFixture {
 CanvasPresenceService presence;CanvasPresenceStore store;RedisCache cache;LoginUser login;String flow;
 @BeforeEach void canvasSetup(){login=(LoginUser)SecurityContextHolder.getContext().getAuthentication().getPrincipal();login.setToken("fixture-current-platform-session");login.setExpireTime(System.currentTimeMillis()+60000);cache=mock(RedisCache.class);when(cache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY+login.getToken())).thenReturn(login);store=mock(CanvasPresenceStore.class);var details=mock(UserDetailsServiceImpl.class);when(details.createLoginUser(any())).thenAnswer(call->{var user=users.selectUserById(42L);return new LoginUser(42L,8L,user,permissions.getMenuPermission(user));});presence=new CanvasPresenceService(identities,new DefaultPersonalSpaceService(spaces,identities,access),workflows,new PlatformExecutionIdentity(users,details),cache,store);flow=workflows.create(space,JSONObject.of("name","presence-flow")).getString("flowId");}
 CanvasPresenceService.Binding binding(){return presence.bind(Long.toString(space),null,flow);}
 @Test void originalPingAndCountStaySeparateAndUseExactBoundSpace(){var binding=binding();when(store.touch(space,flow,42L,"connection")).thenReturn(2L);when(store.count(space,flow)).thenReturn(3L);assertEquals(2,presence.enter(binding,"connection"));assertEquals("pong",presence.message(binding,"connection","ping"));assertEquals("3",presence.message(binding,"connection","count"));presence.leave(binding,"connection");verify(store,times(2)).touch(space,flow,42L,"connection");verify(store).remove(space,flow,42L,"connection");assertFalse(binding.toString().contains(login.getToken()));}
 @Test void revokedPlatformSessionCannotHeartbeat(){var binding=binding();when(cache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY+login.getToken())).thenReturn(null);assertEquals(401,assertThrows(ServiceException.class,()->presence.message(binding,"connection","ping")).getCode());verifyNoInteractions(store);}
 @Test void currentPlatformPermissionIsRecheckedForExistingConnection()throws Exception{var binding=binding();revoke("paiflow:workflow:query");assertEquals(403,assertThrows(ServiceException.class,()->presence.message(binding,"connection","ping")).getCode());verifyNoInteractions(store);}
 @Test void suppliedSpaceCannotSelectForeignFlowAndOldConnectionCannotSurviveMembershipRemoval()throws Exception{assertEquals(400,assertThrows(ServiceException.class,()->presence.bind(Long.toString(space),Long.toString(space+1),flow)).getCode());var binding=binding();sql("DELETE FROM paiflow_space_member WHERE space_id="+space+" AND user_id=42");assertEquals(404,assertThrows(ServiceException.class,()->presence.message(binding,"connection","count")).getCode());verifyNoInteractions(store);}
}
