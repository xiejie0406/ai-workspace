package com.ruoyi.mixun.integration;
import java.util.*;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.Test;
import org.redisson.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.mixun.api.ChatGroupApi;
import com.ruoyi.mixun.model.ChatGroup;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.ChatGroupCreateParam;
import com.ruoyi.mixun.common.constant.RedisKeys;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
class GroupIdentityContractTest {
    @Test void existingGroupResponseKeepsFullLongIdentifierAsString(){
        ChatGroupApi api=new ChatGroupApi();IUserService users=mock(IUserService.class);IChatGroupService groups=mock(IChatGroupService.class);IChatGroupUserService members=mock(IChatGroupUserService.class);RedissonClient redis=mock(RedissonClient.class);RMap<String,List<Object>> room=mock(RMap.class);
        ReflectionTestUtils.setField(api,"userService",users);ReflectionTestUtils.setField(api,"chatGroupService",groups);ReflectionTestUtils.setField(api,"chatGroupUserService",members);ReflectionTestUtils.setField(api,"redissonClient",redis);
        when(users.getUidByToken("test-token")).thenReturn(1L);ChatGroup group=new ChatGroup();group.setId(Long.MAX_VALUE);when(groups.list(any(Wrapper.class))).thenReturn(List.of(group));when(members.count(any(Wrapper.class))).thenReturn(3L);when(redis.<String,List<Object>>getMap(RedisKeys.GROUP_ID_USER_ID_MAP)).thenReturn(room);when(room.get(Long.toString(Long.MAX_VALUE))).thenReturn(List.of(1L,2L,3L));
        ChatGroupCreateParam input=new ChatGroupCreateParam();input.setUidList(List.of(2L,3L));var response=api.create(Map.of("x-app-token","test-token"),input);assertEquals("9223372036854775807",response.getData());
    }
}
