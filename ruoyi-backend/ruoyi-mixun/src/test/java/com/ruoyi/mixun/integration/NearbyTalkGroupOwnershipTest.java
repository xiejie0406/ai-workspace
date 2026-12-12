package com.ruoyi.mixun.integration;

import java.util.*;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.mixun.api.NearbyTalkApi;
import com.ruoyi.mixun.model.NearbyTalkGroup;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class NearbyTalkGroupOwnershipTest {
    private final NearbyTalkApi api=new NearbyTalkApi();
    private final INearbyTalkGroupService groups=mock(INearbyTalkGroupService.class);
    private final INearbyTalkService talks=mock(INearbyTalkService.class);
    private final Map<String,String> headers=Map.of("x-app-token","test-token");
    NearbyTalkGroupOwnershipTest(){
        IUserService users=mock(IUserService.class);when(users.getUidByToken("test-token")).thenReturn(1L);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"nearbyTalkGroupService",groups);ReflectionTestUtils.setField(api,"nearbyTalkService",talks);
    }
    private NearbyTalkGroupParam groupParam(){var value=new NearbyTalkGroupParam();value.setId(7L);value.setGroupName("本人分组");return value;}
    private NearbyTalkGroupAddParam contents(){var value=new NearbyTalkGroupAddParam();value.setId(7L);value.setTalkIds(List.of(9L));return value;}
    private IdPageParam page(){var value=new IdPageParam();value.setId(7L);return value;}
    private NearbyTalkGroup group(long uid,String ids){var value=new NearbyTalkGroup();value.setId(7L);value.setUid(uid);value.setTalkIds(ids);return value;}
    @Test void foreignGroupCannotBeModifiedDeletedReadOrHaveContentsChanged(){
        when(groups.getOne(any(Wrapper.class))).thenReturn(group(2,"[9]"));
        assertNotEquals(0,api.modifyTalkGroup(headers,groupParam()).getCode());
        assertNotEquals(0,api.delTalkGroup(headers,groupParam()).getCode());
        assertNotEquals(0,api.accordingGroupQuery(headers,page()).getCode());
        assertNotEquals(0,api.addTalkGroupTalk(headers,contents()).getCode());
        assertNotEquals(0,api.delTalkGroupTalk(headers,contents()).getCode());
        verify(groups,never()).update(any(Wrapper.class));verify(groups,never()).delTalkGroup(anyLong());verifyNoInteractions(talks);
    }
    @Test void ownRenameAndContentWritesIncludeUidAndOwnDeleteRemainsAvailable(){
        when(groups.getOne(any(Wrapper.class))).thenReturn(group(1,"[8]"));when(groups.update(any(Wrapper.class))).thenReturn(true);
        assertEquals(0,api.modifyTalkGroup(headers,groupParam()).getCode());assertEquals(0,api.addTalkGroupTalk(headers,contents()).getCode());assertEquals(0,api.delTalkGroupTalk(headers,contents()).getCode());assertEquals(0,api.delTalkGroup(headers,groupParam()).getCode());
        verify(groups,times(3)).update(argThat((Wrapper<NearbyTalkGroup> wrapper)->wrapper.getSqlSegment().contains("uid")&&((UpdateWrapper<NearbyTalkGroup>)wrapper).getParamNameValuePairs().containsValue(1L)));
        verify(groups).delTalkGroup(7L);verifyNoInteractions(talks);
    }
    @Test void ownEmptyGroupNeverFallsThroughToUnrestrictedTalkQuery(){
        for(String ids:new String[]{null,"","[]"}){
            when(groups.getOne(any(Wrapper.class))).thenReturn(group(1,ids));var response=api.accordingGroupQuery(headers,page());assertEquals(0,response.getCode());assertTrue(response.getData().isEmpty());
        }
        verifyNoInteractions(talks);
    }
    @Test void createAndListStayBoundToCurrentMember(){
        when(groups.save(any(NearbyTalkGroup.class))).thenReturn(true);when(groups.list(any(Wrapper.class))).thenReturn(List.of(group(1,null)));
        assertEquals(0,api.addTalkGroup(headers,groupParam()).getCode());verify(groups).save(argThat(group->Long.valueOf(1L).equals(group.getUid())));
        assertEquals(1,api.queryTalkGroup(headers).getData().size());
        verify(groups).list(argThat((Wrapper<NearbyTalkGroup> wrapper)->wrapper.getSqlSegment().contains("uid")));
    }
    @Test void deletingAnEmptyOwnGroupDoesNotDeleteAnyLikeRows(){
        var service=new com.ruoyi.mixun.service.business.impl.NearbyTalkGroupServiceImpl();
        var mapper=mock(com.ruoyi.mixun.mapper.NearbyTalkGroupMapper.class);
        var likes=mock(com.ruoyi.mixun.mapper.NearbyTalkLikeShareMapper.class);
        ReflectionTestUtils.setField(service,"nearbyTalkGroupMapper",mapper);ReflectionTestUtils.setField(service,"nearbyTalkLikeShareMapper",likes);
        when(mapper.selectOne(any(Wrapper.class))).thenReturn(group(1,"[]"));
        service.delTalkGroup(7L);verify(mapper).delete(any(Wrapper.class));verifyNoInteractions(likes);
    }
}
