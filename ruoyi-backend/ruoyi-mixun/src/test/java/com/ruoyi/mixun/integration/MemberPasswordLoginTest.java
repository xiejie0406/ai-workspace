package com.ruoyi.mixun.integration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.mixun.api.UserApi;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.impl.UserValidator;
import com.ruoyi.mixun.vo.UserPasswordLoginParam;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class MemberPasswordLoginTest {
    @Test void validBcryptPasswordIssuesExistingMemberToken() throws Exception {
        UserApi api=new UserApi();IUserService users=mock(IUserService.class);UserTokenOperator tokens=mock(UserTokenOperator.class);UserValidator validator=mock(UserValidator.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userTokenOperator",tokens);ReflectionTestUtils.setField(api,"userValidator",validator);
        User user=new User();user.setUid(11L);user.setPassword(SecurityUtils.encryptPassword("correct-test-password"));when(users.selectNormalUserByPassword("member-test")).thenReturn(user);when(tokens.addUserToken(11L)).thenReturn("test-member-token");
        UserPasswordLoginParam input=new UserPasswordLoginParam();input.setMixunId("member-test");input.setPassword("correct-test-password");
        var result=api.loginByUserPassword(Map.of(),input);assertEquals(0,result.getCode());assertEquals("test-member-token",result.getData().getToken());verify(validator).validateLoginForbidden(11L);
    }
    @Test void wrongPasswordNeverIssuesToken() throws Exception {
        UserApi api=new UserApi();IUserService users=mock(IUserService.class);UserTokenOperator tokens=mock(UserTokenOperator.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userTokenOperator",tokens);
        User user=new User();user.setUid(11L);user.setPassword(SecurityUtils.encryptPassword("correct-test-password"));when(users.selectNormalUserByPassword("member-test")).thenReturn(user);
        UserPasswordLoginParam input=new UserPasswordLoginParam();input.setMixunId("member-test");input.setPassword("incorrect-test-password");
        assertNotEquals(0,api.loginByUserPassword(Map.of(),input).getCode());verifyNoInteractions(tokens);
    }
    @Test void unknownHistoricalPasswordFormatFailsClosed() throws Exception {
        UserApi api=new UserApi();IUserService users=mock(IUserService.class);UserTokenOperator tokens=mock(UserTokenOperator.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userTokenOperator",tokens);
        User user=new User();user.setUid(11L);user.setPassword("legacy-unsupported-format");when(users.selectNormalUserByPassword("member-test")).thenReturn(user);
        UserPasswordLoginParam input=new UserPasswordLoginParam();input.setMixunId("member-test");input.setPassword("legacy-unsupported-format");
        assertNotEquals(0,api.loginByUserPassword(Map.of(),input).getCode());verifyNoInteractions(tokens);
    }
}
