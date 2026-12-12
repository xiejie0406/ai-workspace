package com.ruoyi.mixun.integration;

import java.util.Map;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.mixun.api.UserApi;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.dto.business.UserInfoReply;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.security.UserTokenOperator;
import com.ruoyi.mixun.service.business.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberInfoReadAndSecretsTest {
    private final UserApi api=new UserApi();
    private final IUserService users=mock(IUserService.class);
    private final IUserinfoService profiles=mock(IUserinfoService.class);
    private final ISingleBottleUserService singles=mock(ISingleBottleUserService.class);
    private final OssProperties oss=mock(OssProperties.class);
    private final User user=new User();
    private final Userinfo profile=new Userinfo();
    private final Map<String,String> headers=Map.of("x-app-token","test-token");
    MemberInfoReadAndSecretsTest(){
        var tokens=mock(UserTokenOperator.class);var wallets=mock(IUserWalletBalanceService.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userinfoService",profiles);ReflectionTestUtils.setField(api,"singleBottleUserService",singles);ReflectionTestUtils.setField(api,"userTokenOperator",tokens);ReflectionTestUtils.setField(api,"userWalletBalanceService",wallets);ReflectionTestUtils.setField(api,"ossProperties",oss);
        when(tokens.getUidByToken("test-token")).thenReturn(21L);user.setUid(21L);profile.setUid(21L);
        when(users.getById(21L)).thenReturn(user);when(profiles.selectByUid(21L)).thenReturn(profile);when(oss.getImgDomain()).thenReturn("https://images.invalid/");
    }
    @Test void ownInformationAllowsNullAndEmptyAvatar(){
        for(String icon:new String[]{null,""}){
            profile.setIcon(icon);var result=api.getInfo(headers);assertEquals(0,result.getCode());assertEquals(icon,result.getData().getUserinfo().getIcon());
        }
        verify(profiles,never()).updateUserinfoByUid(any());
    }
    @Test void singleBottleInformationAllowsNullAvatarAndRejectsMissingProfile(){
        var single=new SingleBottleUser();single.setUid(21L);when(singles.selectByUid(21L)).thenReturn(single);
        var result=api.bySingleUser(headers);assertEquals(0,result.getCode());assertNull(result.getData().getUserinfo().getIcon());
        when(singles.selectByUid(21L)).thenReturn(null);assertNotEquals(0,api.bySingleUser(headers).getCode());
    }
    @Test void relativeAvatarUsesConfiguredDomainAndHttpAvatarIsPreserved(){
        profile.setIcon("profiles/a.png");assertEquals("https://images.invalid/profiles/a.png",api.getInfo(headers).getData().getUserinfo().getIcon());
        profile.setIcon("https://existing.invalid/a.png");assertEquals("https://existing.invalid/a.png",api.getInfo(headers).getData().getUserinfo().getIcon());
        when(oss.getImgDomain()).thenReturn(null);profile.setIcon("profiles/a.png");assertEquals("profiles/a.png",api.getInfo(headers).getData().getUserinfo().getIcon());
    }
    @Test void missingOwnUserOrProfileReturnsControlledFailure(){
        when(profiles.selectByUid(21L)).thenReturn(null);assertNotEquals(0,api.getInfo(headers).getCode());
        when(users.getById(21L)).thenReturn(null);assertNotEquals(0,api.getInfo(headers).getCode());
    }
    @Test void nestedUserSecretsAreSuppressedByJacksonAndBothFastjsonBoundaries(){
        user.setPassword("synthetic-password-marker");user.setSessionKey("synthetic-session-marker");
        var reply=new UserInfoReply();reply.setUser(user);
        var jackson=JsonMapper.builder().build().valueToTree(reply).get("user");
        assertFalse(jackson.has("password"));assertFalse(jackson.has("sessionKey"));assertEquals(21L,jackson.get("uid").longValue());
        var legacy=com.alibaba.fastjson.JSON.parseObject(com.alibaba.fastjson.JSON.toJSONString(reply)).getJSONObject("user");
        assertFalse(legacy.containsKey("password"));assertFalse(legacy.containsKey("sessionKey"));
        var current=com.alibaba.fastjson2.JSON.parseObject(com.alibaba.fastjson2.JSON.toJSONString(reply)).getJSONObject("user");
        assertFalse(current.containsKey("password"));assertFalse(current.containsKey("sessionKey"));
        assertFalse(user.toString().contains("synthetic-password-marker"));assertFalse(user.toString().contains("synthetic-session-marker"));
    }
    @Test void jsonInputAndJavaPasswordVerificationRemainAvailable() throws Exception {
        String hash=SecurityUtils.encryptPassword("synthetic-test-password");String json="{\"uid\":21,\"password\":\""+hash+"\",\"sessionKey\":\"synthetic-session-marker\"}";
        var jackson=JsonMapper.builder().build().readValue(json,User.class);
        var legacy=com.alibaba.fastjson.JSON.parseObject(json,User.class);var current=com.alibaba.fastjson2.JSON.parseObject(json,User.class);
        for(User value:new User[]{jackson,legacy,current}){assertEquals(hash,value.getPassword());assertEquals("synthetic-session-marker",value.getSessionKey());assertTrue(SecurityUtils.matchesPassword("synthetic-test-password",value.getPassword()));assertFalse(SecurityUtils.matchesPassword("wrong-test-password",value.getPassword()));}
    }
}
