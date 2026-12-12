package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.api.NearbyTalkApi;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.*;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class NearbyTalkVisibilityTest {
    NearbyTalkApi api; INearbyTalkService talks; IUserService users;
    INearbyTalkCommentService comments; RedissonClient redis;
    MixunTalkVisibility visibility; IFollowService follows; IUserinfoService profiles;
    NearbyTalk publicTalk,privateTalk;
    @BeforeEach void setup() throws Exception {
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(new org.springframework.mock.web.MockHttpServletRequest()));
        api=new NearbyTalkApi();
        for(var field:NearbyTalkApi.class.getDeclaredFields()) if(field.isAnnotationPresent(Autowired.class)) {
            field.setAccessible(true);field.set(api,mock(field.getType(),RETURNS_DEEP_STUBS));
        }
        talks=mock(INearbyTalkService.class);users=mock(IUserService.class);comments=mock(INearbyTalkCommentService.class);
        follows=mock(IFollowService.class,RETURNS_DEEP_STUBS);profiles=mock(IUserinfoService.class);redis=mock(RedissonClient.class,RETURNS_DEEP_STUBS);
        visibility=new MixunTalkVisibility(follows,profiles,redis);
        ReflectionTestUtils.setField(api,"talkVisibility",visibility);ReflectionTestUtils.setField(api,"nearbyTalkService",talks);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"userinfoService",profiles);
        ReflectionTestUtils.setField(api,"nearbyTalkCommentService",comments);ReflectionTestUtils.setField(api,"redissonClient",redis);
        when(users.getUidByToken("A")).thenReturn(4363L);when(users.getUidByToken("B")).thenReturn(4364L);
        publicTalk=talk(271L,0);privateTalk=talk(272L,1);
        when(talks.getById(271L)).thenReturn(publicTalk);when(talks.getById(272L)).thenReturn(privateTalk);
        when(talks.getPageV2(any(),any())).thenReturn(List.of(publicTalk,privateTalk));
    }
    @AfterEach void cleanup(){org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();}
    NearbyTalk talk(long id,int onlySelf) {var talk=new NearbyTalk();talk.setId(id);talk.setUid(4364L);talk.setStatus(1);talk.setDeleted(0);talk.setOnlyCircle("0");talk.setOnlyOneself(onlySelf);talk.setContent("synthetic-"+id);talk.setPv(0L);return talk;}
    Map<String,String> headers(String actor){return Map.of("x-app-token",actor,"x-app-common","{\"platType\":3}");}
    NearbyTalkPageParam page(){var p=new NearbyTalkPageParam();p.setPage(1);p.setSize(10);p.setContent("MXUAT-SOCIAL-LOCAL-01");return p;}

    @Test void actualFrontendSearchRouteFiltersAAndBIndependentlyWithoutSharedCache() {
        assertEquals(List.of(271L),api.nearbyTalkList(headers("A"),page()).getData().stream().map(x->x.getId()).toList());
        assertEquals(List.of(271L,272L),api.nearbyTalkList(headers("B"),page()).getData().stream().map(x->x.getId()).toList());
        assertEquals(List.of(271L),api.nearbyTalkList(headers("A"),page()).getData().stream().map(x->x.getId()).toList());
        verify(redis,never()).getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
    }
    @Test void locationAndNicknameAppendedRowsStillPassTheSameGate() {
        var p=page();p.setLatitude("30");p.setLongitude("120");
        assertEquals(1,api.nearbyTalkList(headers("A"),p).getData().size());
        when(talks.getPageV2(any(),any())).thenReturn(List.of(privateTalk));
        assertTrue(api.nearbyTalkList(headers("A"),page()).getData().isEmpty());
    }
    @Test void privateDetailCommentAndReactionDenyBeforeWritesOrCommentExposure() throws Exception {
        var detail=new NearbyTalkParam();detail.setId(272L);
        assertNotEquals(0,api.detail(headers("A"),detail).getCode());
        var comment=new NearbyTalkCommentParam();comment.setTalkId(272L);comment.setCommentId(0L);comment.setCommentContent("must not write");
        assertNotEquals(0,api.comment(headers("A"),comment).getCode());
        var reaction=new NearbyTalkLikeShareParam();reaction.setTalkId(272L);reaction.setType(1);
        assertNotEquals(0,api.likeShare(headers("A"),reaction).getCode());
        verifyNoInteractions(comments);verify(talks,never()).updateById(any());
    }
    @Test void foreignCommentCannotBeRepliedToThroughPublicTalk() {
        var quoted=new NearbyTalkComment();quoted.setTalkId(272L);when(comments.getById(257L)).thenReturn(quoted);
        var body=new NearbyTalkCommentParam();body.setTalkId(271L);body.setCommentId(257L);body.setCommentContent("wrong parent");
        assertNotEquals(0,api.comment(headers("A"),body).getCode());verify(comments,never()).save(any());
    }
    @Test void allCommentPagesAndArbitraryMessageIdsRespectViewer() {
        var a=new NearbyTalkComment();a.setId(1L);a.setTalkId(271L);var b=new NearbyTalkComment();b.setId(2L);b.setTalkId(272L);
        when(comments.getCommentPage(anyInt(),anyInt())).thenReturn(List.of(a,b));
        assertEquals(1,api.commentList(headers("A"),page()).getData().size());
        assertEquals(2,api.commentList(headers("B"),page()).getData().size());
        var p=page();p.setIdList(List.of(272L));assertNotEquals(0,api.pageByMsg(headers("A"),p).getCode());
        verify(talks,never()).getPageByMsg(any(),anyInt(),anyInt(),any(),any(),any());
    }
    @Test void onlyOwnerCanEditAndReadPermissionSettings() throws Exception {
        var edit=new NearbyTalkModifyParam();edit.setId(272L);edit.setOnlyOneself(0);
        assertNotEquals(0,api.ModifyAuthority(headers("A"),edit).getCode());
        var id=new NearbyTalkParam();id.setId(272L);assertNotEquals(0,api.queryModification(headers("A"),id).getCode());
        verify(talks,never()).update(any(Wrapper.class));
        when(talks.update(any(Wrapper.class))).thenReturn(true);
        assertEquals(0,api.ModifyAuthority(headers("B"),edit).getCode());
        var capture=ArgumentCaptor.forClass(Wrapper.class);verify(talks).update(capture.capture());
        assertTrue(capture.getValue().getSqlSegment().contains("uid ="));
        assertTrue(capture.getValue().getSqlSegment().contains("id ="));
    }
    @Test void forwardedPrivateSourcesAndDeletedItemsCannotLeak() {
        var forward=talk(273L,0);forward.setUid(4363L);forward.setForwardId(272L);
        when(talks.getPageV2(any(),any())).thenReturn(List.of(forward));
        assertTrue(api.nearbyTalkList(headers("A"),page()).getData().isEmpty());
        assertEquals(1,api.nearbyTalkList(headers("B"),page()).getData().size());
        publicTalk.setDeleted(1);assertFalse(visibility.canView(publicTalk,4364L));
    }
    @Test void csvIdentityIsExactAndFanCircleLevelRestrictionsRemain() {
        publicTalk.setNotAnyoneSee("4363,4365");assertFalse(visibility.canView(publicTalk,4363L));assertTrue(visibility.canView(publicTalk,436L));
        publicTalk.setNotAnyoneSee(null);publicTalk.setAnyoneSee("4363,4365");assertTrue(visibility.canView(publicTalk,4363L));assertFalse(visibility.canView(publicTalk,436L));
        publicTalk.setAnyoneSee(null);publicTalk.setOnlyFans(1);assertFalse(visibility.canView(publicTalk,4363L));
        when(follows.count(any(Wrapper.class))).thenReturn(1L);assertTrue(visibility.canView(publicTalk,4363L));
        publicTalk.setOnlyFans(0);publicTalk.setMemberLevel(2);assertFalse(visibility.canView(publicTalk,4363L));
        var p=new Userinfo();p.setMemberLevel(2);when(profiles.selectByUid(4363L)).thenReturn(p);assertTrue(visibility.canView(publicTalk,4363L));
        publicTalk.setOnlyCircle("66713");assertFalse(visibility.canView(publicTalk,4363L));
        when(redis.<String,Set<String>>getMap(RedisKeys.CIRCLE_ID_USER_ID_BY_TAG_MAP+java.time.LocalDate.now().minusDays(2)).get("66713")).thenReturn(Set.of("4363"));
        assertTrue(visibility.canView(publicTalk,4363L));
    }
    @Test void authorizedViewerCanSeeFanAndExplicitlyAllowedTalksOnOtherHomepage() {
        var param=new NearbyTalkOtherHomeParam();param.setUid(4364L);param.setPage(1);param.setSize(10);
        publicTalk.setOnlyFans(1);when(follows.count(any(Wrapper.class))).thenReturn(1L);
        when(talks.getPageByUidAndTime(any(),eq(4364L))).thenAnswer(invocation -> new ArrayList<>(List.of(publicTalk,privateTalk)));
        assertEquals(1,api.talkListByOther(headers("A"),param).getData().getNearbyTalkListReplies().size());
        publicTalk.setOnlyFans(0);publicTalk.setAnyoneSee("4363,4365");
        assertEquals(1,api.talkListByOther(headers("A"),param).getData().getNearbyTalkListReplies().size());
    }
    @Test void actualLegacyNullAndNumericZeroDefaultsKeepOtherPublicPostsVisible() {
        publicTalk.setOpen(1);publicTalk.setOnlyFans(0);publicTalk.setMemberLevel(0);
        for(String circle:new String[]{null,"0",""}) {
            publicTalk.setOnlyCircle(circle);privateTalk.setOnlyCircle(circle);
            assertTrue(visibility.canView(publicTalk,4363L));assertFalse(visibility.canView(privateTalk,4363L));
            assertTrue(visibility.canView(publicTalk,4364L));assertTrue(visibility.canView(privateTalk,4364L));
        }
        publicTalk.setMemberLevel(null);assertTrue(visibility.canView(publicTalk,4363L));
    }
    @Test void actualFrontendRouteFillsVisiblePageBeyondTenPrivateCandidatesAndKeepsSearch() {
        var rows=new ArrayList<NearbyTalk>();for(int i=0;i<10;i++)rows.add(talk(1000+i,1));rows.add(publicTalk);
        when(talks.getPageV2(any(),any())).thenAnswer(invocation->{
            NearbyTalkPageParam query=invocation.getArgument(1);
            assertEquals("MXUAT-SOCIAL-LOCAL-01",query.getContent());assertEquals(100,query.getSize());
            return rows;
        });
        var request=page();
        assertEquals(List.of(271L),api.nearbyTalkList(headers("A"),request).getData().stream().map(x->x.getId()).toList());
        assertEquals(10,request.getSize());assertEquals(1,request.getPage());
    }
    @Test void mySearchKeepsUidAndBindsContentRatherThanIgnoringIt() {
        when(talks.page(any(com.baomidou.mybatisplus.extension.plugins.pagination.Page.class),any(Wrapper.class)))
                .thenAnswer(invocation->{
                    var query=(com.baomidou.mybatisplus.core.conditions.AbstractWrapper<?,?,?>)invocation.getArgument(1);
                    assertTrue(query.getSqlSegment().contains("uid ="));
                    assertTrue(query.getSqlSegment().contains("content LIKE"));
                    assertTrue(query.getParamNameValuePairs().containsValue(4363L));
                    assertTrue(query.getParamNameValuePairs().containsValue("%MXUAT-SOCIAL-LOCAL-01%"));
                    var result=new com.baomidou.mybatisplus.extension.plugins.pagination.Page<NearbyTalk>(1,10);
                    result.setRecords(List.of());return result;
                });
        assertTrue(api.talkListMy(headers("A"),page()).getData().isEmpty());
    }
    @Test void messageIdPreflightRejectsInvalidPagesAndOversizedListsBeforeAnyIdQuery() {
        var p=page();p.setPage(0);p.setIdList(Collections.nCopies(10000,271L));
        assertThrows(RuntimeException.class,()->api.pageByMsg(headers("A"),p));
        verifyNoInteractions(talks,users);
        p.setPage(1);assertNotEquals(0,api.pageByMsg(headers("A"),p).getCode());
        verify(talks,never()).getById(anyLong());
        p.setIdList(Arrays.asList(null,271L));assertNotEquals(0,api.pageByMsg(headers("A"),p).getCode());
        p.setIdList(List.of(-1L));assertNotEquals(0,api.pageByMsg(headers("A"),p).getCode());
        verify(talks,never()).getById(anyLong());
    }
    @Test void maximumHundredDuplicateIdsAreDeduplicatedBeforeQueryWithoutChangingCaller() {
        var p=page();p.setIdList(Collections.nCopies(100,271L));
        assertEquals(0,api.pageByMsg(headers("A"),p).getCode());
        verify(talks,times(1)).getById(271L);
        var ids=ArgumentCaptor.forClass(List.class);
        verify(talks).getPageByMsg(any(),eq(1),eq(100),any(),ids.capture(),eq(4363L));
        assertEquals(List.of(271L),ids.getValue());assertEquals(100,p.getIdList().size());
    }
}
