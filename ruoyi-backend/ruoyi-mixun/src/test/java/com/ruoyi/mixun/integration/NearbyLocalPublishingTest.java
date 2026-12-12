package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.api.NearbyTalkApi;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.util.baidu.*;
import com.ruoyi.mixun.vo.business.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.redisson.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class NearbyLocalPublishingTest {
    private MixunNearbyPublishingPolicy local(BaiduAuditUtil audit) {
        var policy = new MixunNearbyPublishingPolicy(audit);
        ReflectionTestUtils.setField(policy,"mode","LOCAL_DIRECT"); return policy;
    }
    @Test void defaultStillRequiresRealSupplierAndInvalidModeFailsClosed() {
        var policy = new MixunNearbyPublishingPolicy(new BaiduAuditUtil());
        assertEquals(false,policy.describe().get("automaticAudit"));
        assertThrows(RuntimeException.class,()->policy.rejectionReason("文本",null));
        ReflectionTestUtils.setField(policy,"mode","unexpected");
        assertThrows(IllegalStateException.class,()->policy.rejectionReason("文本",null));
    }
    @Test void supplierRejectionIsPreservedAndImageReasonIsNotLost() {
        var audit=mock(BaiduAuditUtil.class);var policy=new MixunNearbyPublishingPolicy(audit);
        var pass=new CheckResult();pass.setIsPass(true);
        var reject=new CheckResult();reject.setIsPass(false);reject.setMsg("图片拒绝样本");
        when(audit.textCheck("文字")).thenReturn(pass);when(audit.textImg("image")).thenReturn(reject);
        assertEquals("图片拒绝样本",policy.rejectionReason("文字","image"));
        verify(audit).textCheck("文字");verify(audit).textImg("image");
        reject.setMsg(null); assertEquals("图片未通过审核",policy.rejectionReason("文字","image"));
    }
    @Test void localModeIsExplicitAndNeverPretendsSupplierApproval() {
        var audit=mock(BaiduAuditUtil.class);var policy=local(audit);
        assertNull(policy.rejectionReason("文字","image"));
        assertEquals("LOCAL_DIRECT",policy.describe().get("mode"));
        assertEquals(false,policy.describe().get("automaticAudit"));
        assertEquals(MixunNearbyPublishingPolicy.LOCAL_NOTICE,policy.success().getMsg());
        verifyNoInteractions(audit);
    }
    @Test void localSaveKeepsActorPublicationAndVisibilityRules() throws Exception {
        var audit=mock(BaiduAuditUtil.class);var api=new NearbyTalkApi();
        var users=mock(IUserService.class);when(users.getUidByToken("fixture")).thenReturn(4363L);
        var talks=mock(INearbyTalkService.class);when(talks.save(any())).thenReturn(true);
        var redis=mock(RedissonClient.class,RETURNS_DEEP_STUBS);
        ReflectionTestUtils.setField(api,"publishingPolicy",local(audit));ReflectionTestUtils.setField(api,"userService",users);
        ReflectionTestUtils.setField(api,"nearbyTalkService",talks);ReflectionTestUtils.setField(api,"redissonClient",redis);
        var body=new NearbyTalkSaveParam();body.setContent("【本地样本】仅本人内容");body.setOnlyOneself(1);
        var result=api.save(Map.of("x-app-token","fixture"),body);
        assertEquals(0,result.getCode());assertEquals(MixunNearbyPublishingPolicy.LOCAL_NOTICE,result.getMsg());
        var saved=ArgumentCaptor.forClass(NearbyTalk.class);verify(talks).save(saved.capture());
        assertEquals(4363L,saved.getValue().getUid());assertEquals(1,saved.getValue().getStatus());
        assertEquals(1,saved.getValue().getOnlyOneself());assertNull(saved.getValue().getOnlyFans());
        verifyNoInteractions(audit);
    }
    @Test void disabledSupplierDoesNotPersistAndCommentUsesExistingBusinessWrites() {
        var api=new NearbyTalkApi();var users=mock(IUserService.class);when(users.getUidByToken("fixture")).thenReturn(4364L);
        var comments=mock(INearbyTalkCommentService.class);var talks=mock(INearbyTalkService.class);
        ReflectionTestUtils.setField(api,"publishingPolicy",new MixunNearbyPublishingPolicy(new BaiduAuditUtil()));
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"nearbyTalkCommentService",comments);
        ReflectionTestUtils.setField(api,"nearbyTalkService",talks);
        var visible = mock(MixunTalkVisibility.class);when(visible.canView(any(),any())).thenReturn(true);
        ReflectionTestUtils.setField(api,"talkVisibility",visible);
        var initialTalk=new NearbyTalk();initialTalk.setId(100L);initialTalk.setUid(4363L);initialTalk.setCommentNum(0L);
        when(talks.getById(100L)).thenReturn(initialTalk);
        when(talks.getOne(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(initialTalk);
        var body=new NearbyTalkCommentParam();body.setTalkId(100L);body.setCommentId(0L);body.setCommentContent("【本地样本】评论");
        assertThrows(RuntimeException.class,()->api.comment(Map.of("x-app-token","fixture"),body));
        verifyNoInteractions(comments);verify(talks,never()).updateById(any());
        var audit=mock(BaiduAuditUtil.class);ReflectionTestUtils.setField(api,"publishingPolicy",local(audit));
        when(comments.save(any())).thenReturn(true);var talk=new NearbyTalk();talk.setId(100L);talk.setUid(4363L);talk.setCommentNum(0L);
        when(talks.getById(100L)).thenReturn(talk);when(talks.getOne(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(talk);when(talks.updateById(any())).thenReturn(true);
        ReflectionTestUtils.setField(api,"redissonClient",mock(RedissonClient.class,RETURNS_DEEP_STUBS));
        var messages=mock(INearbyTalkMsgService.class);when(messages.save(any())).thenReturn(true);ReflectionTestUtils.setField(api,"nearbyTalkMsgService",messages);
        assertEquals(0,api.comment(Map.of("x-app-token","fixture"),body).getCode());
        var saved=ArgumentCaptor.forClass(NearbyTalkComment.class);verify(comments).save(saved.capture());
        assertEquals(4364L,saved.getValue().getUid());assertEquals(2,saved.getValue().getType());
        assertEquals(1L,talk.getCommentNum());verify(messages).save(any());verifyNoInteractions(audit);
    }

    @Test void failedPublishNeverReportsSuccessOrPushesAndUsesNamedTransaction() throws Exception {
        var api=new NearbyTalkApi();var users=mock(IUserService.class);when(users.getUidByToken("fixture")).thenReturn(4364L);
        var talks=mock(INearbyTalkService.class);var redis=mock(RedissonClient.class);var follows=mock(IFollowService.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"nearbyTalkService",talks);
        ReflectionTestUtils.setField(api,"publishingPolicy",local(mock(BaiduAuditUtil.class)));
        ReflectionTestUtils.setField(api,"redissonClient",redis);ReflectionTestUtils.setField(api,"followService",follows);
        var body=new NearbyTalkSaveParam();body.setContent("保存失败测试");
        assertThrows(RuntimeException.class,()->api.save(Map.of("x-app-token","fixture"),body));
        assertThrows(RuntimeException.class,()->api.saveV3(Map.of("x-app-token","fixture"),body));
        verifyNoInteractions(redis,follows);
        for(String method:new String[]{"save","saveV3"}) assertTrue(NearbyTalkApi.class
                .getMethod(method,Map.class,NearbyTalkSaveParam.class).isAnnotationPresent(MixunTransactional.class));
    }

    @Test void failedCommentOrCounterNeverReportsSuccessOrWritesNotification() throws Exception {
        var api=new NearbyTalkApi();var users=mock(IUserService.class);when(users.getUidByToken("fixture")).thenReturn(4364L);
        var comments=mock(INearbyTalkCommentService.class);var talks=mock(INearbyTalkService.class);
        var messages=mock(INearbyTalkMsgService.class);var redis=mock(RedissonClient.class,RETURNS_DEEP_STUBS);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"nearbyTalkCommentService",comments);
        ReflectionTestUtils.setField(api,"nearbyTalkService",talks);ReflectionTestUtils.setField(api,"redissonClient",redis);
        ReflectionTestUtils.setField(api,"nearbyTalkMsgService",messages);ReflectionTestUtils.setField(api,"publishingPolicy",local(mock(BaiduAuditUtil.class)));
        var visible = mock(MixunTalkVisibility.class);when(visible.canView(any(),any())).thenReturn(true);
        ReflectionTestUtils.setField(api,"talkVisibility",visible);
        var initialTalk=new NearbyTalk();initialTalk.setId(100L);initialTalk.setUid(4363L);initialTalk.setCommentNum(0L);
        when(talks.getById(100L)).thenReturn(initialTalk);
        when(talks.getOne(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(initialTalk);
        var body=new NearbyTalkCommentParam();body.setTalkId(100L);body.setCommentId(0L);body.setCommentContent("失败测试");
        assertThrows(RuntimeException.class,()->api.comment(Map.of("x-app-token","fixture"),body));
        verifyNoInteractions(messages,redis);verify(talks,never()).updateById(any());
        when(comments.save(any())).thenReturn(true);var talk=new NearbyTalk();talk.setId(100L);talk.setUid(4363L);talk.setCommentNum(0L);
        when(talks.getById(100L)).thenReturn(talk);when(talks.getOne(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(talk);
        assertThrows(RuntimeException.class,()->api.comment(Map.of("x-app-token","fixture"),body));
        verifyNoInteractions(messages);
        assertTrue(NearbyTalkApi.class.getMethod("comment",Map.class,NearbyTalkCommentParam.class).isAnnotationPresent(MixunTransactional.class));
    }
}
