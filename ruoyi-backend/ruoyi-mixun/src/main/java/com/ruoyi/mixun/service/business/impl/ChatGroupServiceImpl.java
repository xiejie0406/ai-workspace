package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.GroupchatDetails;
import com.ruoyi.mixun.mapper.ChatGroupMapper;
import com.ruoyi.mixun.mapper.ChatGroupUserMapper;
import com.ruoyi.mixun.mapper.UserContactBookMapper;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.service.business.IChatGroupService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.ChatGroupSearchParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.ChatGroupServiceImpl")
@Slf4j
public class ChatGroupServiceImpl extends ServiceImpl<ChatGroupMapper, ChatGroup> implements IChatGroupService {

    @Autowired
    private ChatGroupMapper chatGroupMapper;
    @Autowired
    private ChatGroupUserMapper chatGroupUserMapper;

    @Autowired
    private UserinfoMapper userinfoMapper;
    //    @Autowired
//    private @org.springframework.beans.factory.annotation.Qualifier("mixunTransactionManager") DataSourceTransactionManager txManager;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IUserService userService;
    @Autowired
    private UserContactBookMapper userContactBookMapper;


    /**
     * 退出群聊，如普通群成员退出群聊，则直接退出，若群主退出群聊，则解散该群
     *
     * @param chatGroupUser
     * @return
     */
    @Override
    public boolean quitGroup(ChatGroupUser chatGroupUser) {
        ChatGroupUser groupUser = selectGroupUserByUidAndGroupId(chatGroupUser);
        String groupIdStr = groupUser.getGroupId().toString();
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        log.info("ChatGroupApi.out map={}", map);
        // 普通用户（自己退群）
        if (groupUser.getRole() == 0) {
            int result = chatGroupUserMapper.deleteById(groupUser);
            if (result != 0) {
                List<Object> list = map.get(groupIdStr);
                list.remove(groupUser.getUid().toString());
                map.put(groupIdStr, list);

//                groupUser.setStatus(3);
//                chatGroupUserMapper.updateById(groupUser);
                return true;
            }
        }
        // 群主退出群聊
        if (groupUser.getRole() == 2) {
//            ChatGroup chatGroup = chatGroupMapper.selectById(groupUser.getGroupId());
//            chatGroup.setStatus(1);
//            int result = chatGroupMapper.updateById(chatGroup);
//            chatGroupUserMapper.delete(new QueryWrapper<ChatGroupUser>().eq("group_id", groupIdStr));
            int result = chatGroupUserMapper.deleteById(groupUser);
            if (result != 0) {
                List<Object> list = map.get(groupIdStr);
                list.remove(groupUser.getUid().toString());
                map.put(groupIdStr, list);

                QueryWrapper<ChatGroupUser> groupUserQueryWrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", groupIdStr).last("limit 1");
                ChatGroupUser chatGroupUser1 = chatGroupUserMapper.selectOne(groupUserQueryWrapper);
                if (Objects.nonNull(chatGroupUser1)) {
                    chatGroupUser1.setRole(2);
                    chatGroupUserMapper.updateById(chatGroupUser1);
                    Long groupId = groupUser.getGroupId();
                    ChatGroup chatGroup = chatGroupMapper.selectById(groupId);
                    chatGroup.setLeaderId(groupId);
                    chatGroupMapper.updateById(chatGroup);
                }
                return true;
            }
        }
        return false;
    }



    @Override
    public boolean updateGroupUserRemark(ChatGroupUser chatGroupUser) {
        ChatGroupUser groupUser = selectGroupUserByUidAndGroupId(chatGroupUser);
        if (null == groupUser) {
            return false;
        }
        groupUser.setRemark(chatGroupUser.getRemark());
        groupUser.setNameInGroup(chatGroupUser.getNameInGroup());
        int result = chatGroupUserMapper.updateById(groupUser);
        return result != 0;
    }

    @Override
    public ChatGroupUser selectGroupUserByUidAndGroupId(ChatGroupUser chatGroupUser) {
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<>();
        wrapper
                .eq(Objects.nonNull(chatGroupUser.getUid()), "uid", chatGroupUser.getUid())
                .eq(Objects.nonNull(chatGroupUser.getGroupId()), "group_id", chatGroupUser.getGroupId());
        return chatGroupUserMapper.selectOne(wrapper);
    }

    @Override
    public boolean updateGroupUserNameInGroup(ChatGroupUser chatGroupUser) {
        ChatGroupUser groupUser = selectGroupUserByUidAndGroupId(chatGroupUser);
        if (null == groupUser) {
            return false;
        }
        groupUser.setNameInGroup(chatGroupUser.getNameInGroup());
        int result = chatGroupUserMapper.updateById(groupUser);
        return result != 0;
    }

    @com.ruoyi.mixun.integration.MixunTransactional
    @Override
    public boolean inviteUserToGroup(List<Long> uidList, Long groupId) {
        log.info("ChatGroupApi.in uidList={}", uidList);

        try {
            for (Long uid : uidList) {
                QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uid).eq("group_id", groupId);
                ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(wrapper);
                if (Objects.isNull(chatGroupUser)){
                    User user = userService.getById(uid);
                    ChatGroupUser groupUser = new ChatGroupUser();
                    groupUser.setGroupId(groupId);
                    groupUser.setUid(uid);
                    groupUser.setRole(0);
                    groupUser.setNameInGroup(user.getNickname());
                    chatGroupUserMapper.insert(groupUser);
                }
            }
        } catch (Exception e) {
            log.error("邀请群聊用户过程出现异常", e);
            return false; // 操作失败，返回 false
        }
        // 将新加入群聊的聊天用户加入redis
        String groupIdStr = groupId.toString();
//        List<String> uidStrList = uidList.stream()
//                .map(String::valueOf)
//                .toList();
        List<Object> uidObjectList = uidList.stream()
                .map(userId -> (Object) userId)
                .collect(Collectors.toList());
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        List<Object> list = map.get(groupIdStr);
        log.info("ChatGroupApi.in list={}", list);
        list.addAll(uidObjectList);
        map.put(groupIdStr, list);
        return true;
    }


    @com.ruoyi.mixun.integration.MixunTransactional
    @Override
    public String kickOutUserList(ChatGroupUser groupUser, List<Long> uidList) {
        log.info("ChatGroupApi.kickOut uidList={}", uidList);
        Integer role = groupUser.getRole();
        // 如果用户是普通用户，则无法将群用户踢出群
        if (role == 0) {
            return "只有管理员和群主可以将群成员踢出群聊";
        }
        try {
            for (Long uid : uidList) {
//                ChatGroupUser chatGroupUser = new ChatGroupUser();
//                chatGroupUser.setUid(uid);
//                chatGroupUser.setGroupId(groupUser.getGroupId());
//                ChatGroupUser chatGroupUser1 = selectGroupUserByUidAndGroupId(chatGroupUser);
//                if (chatGroupUser1.getRole() >= groupUser.getRole()) {
//                    return "您没有权限操作";
//                }
//                chatGroupUser1.setStatus(2);
//                chatGroupUserMapper.updateById(chatGroupUser1);

                QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uid).eq("group_id", groupUser.getGroupId());
                chatGroupUserMapper.delete(wrapper);


            }
        } catch (Exception e) {
            log.error("踢出群聊过程出现异常", e);
            throw new RuntimeException("踢出群聊过程出现异常", e); // 抛出异常，触发事务回滚
        }

        // 更新 Redis
        String groupIdStr = groupUser.getGroupId().toString();
        List<String> uidStrList = uidList.stream()
                .map(String::valueOf)
                .toList();
//        RMap<Object, Object> map =redissonClient.getMap (RedisKeys.GROUP_ID_USER_ID_MAP);
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        List<Object> list = map.getOrDefault(groupIdStr, new ArrayList<>());
        log.info("ChatGroupApi.kickOut list={}", list);

        list.removeAll(uidStrList);
        map.put(groupIdStr, list);
        return "操作成功";
    }

    @Override
    public List<ChatGroup> getMyGroupList(Long uidBy) {
        if (null == uidBy || uidBy == 0) {
            log.error("ChatGroupServiceImpl:uid错误");
            return null;
        }
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<>();
        return chatGroupMapper.selectMyGroupListByUid(uidBy);
    }


    public GroupchatDetails AllGroupMembers(ChatGroupSearchParam param,Long uidBy) {
        Long id = param.getId();
        String nickname = param.getNickname();
        ChatGroup chatGroup = chatGroupMapper.selectById(id);
        log.info("ChatGroupApi.AllGroupMembers chatGroup={}", chatGroup);

        if (chatGroup == null) {
            log.warn("ChatGroup not found with id={}", id);
            return new GroupchatDetails(); // 返回一个空的 GroupchatDetails 对象
        }
        if (chatGroup.getStatus() == 1) {
            return new GroupchatDetails();
        }

        GroupchatDetails groupchatDetails = new GroupchatDetails();
        BeanUtils.copyProperties(chatGroup, groupchatDetails);

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<>();
        wrapper.eq("group_id", chatGroup.getId()).orderByDesc("create_time");

        List<ChatGroupUser> groupUserList = chatGroupUserMapper.selectList(wrapper);
        log.info("ChatGroupApi.AllGroupMembers List<ChatGroupUser>={}", groupUserList);

        if (groupUserList.isEmpty()) {
            return groupchatDetails;
        }
        List<Long> uids = groupUserList.stream()
                .map(ChatGroupUser::getUid)
                .collect(Collectors.toList());
        List<Userinfo> userInfos = userinfoMapper.selectList(new QueryWrapper<Userinfo>().in("uid", uids));

        LinkedList<Userinfo> userinfos = new LinkedList<>();
        Long leaderId = chatGroup.getLeaderId();
        QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", leaderId);
        Userinfo userinfo1 = userinfoMapper.selectOne(userinfoQueryWrapper);
        userinfos.addFirst(userinfo1);
        // 使用Stream API过滤掉leaderId对应的用户信息
        List<Userinfo> filteredUserInfos = userInfos.stream()
                .filter(userinfo -> !userinfo.getUid().equals(leaderId))
                .collect(Collectors.toList());

        // 将过滤后的用户信息添加到userinfos中
        userinfos.addAll(filteredUserInfos);
        for (Userinfo userInfo : userinfos) {
            Long uid = userInfo.getUid();

            QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uidBy).eq("related_uid", uid);
            UserContactBook userContactBook = userContactBookMapper.selectOne(bookQueryWrapper);
            if (Objects.nonNull(userContactBook)){
                if (StringUtils.isNotBlank(userContactBook.getRemarkName()) && !userInfo.getNickname().equals(userContactBook.getRemarkName())) {
                    userInfo.setNickname(userContactBook.getRemarkName());
                }
            }

            QueryWrapper<ChatGroupUser> wrapper1 = new QueryWrapper<ChatGroupUser>().eq("uid", uid).eq("group_id", id);
            ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(wrapper1);
            if (Objects.nonNull(chatGroupUser)){
                if (StringUtils.isNotBlank(chatGroupUser.getNameInGroup())){
                    userInfo.setNickname(chatGroupUser.getNameInGroup());
                }
            }
        }
        log.info("ChatGroupApi.AllGroupMembers userInfos={}", userinfos);
        groupchatDetails.setUserinfos(userinfos);
        if (Objects.nonNull(nickname)){
            groupchatDetails.setUserinfos(userinfos.stream()
                    .filter(userinfo -> Objects.nonNull(userinfo.getNickname()) && userinfo.getNickname().contains(nickname))
                    .collect(Collectors.toList()));
        }


        return groupchatDetails;
    }

    @Override
    public GroupchatDetails AllGroupMembersSearch(ChatGroupSearchParam param,Long uidBy) {
        ChatGroup chatGroup = chatGroupMapper.selectById(param.getId());
        log.info("ChatGroupApi.AllGroupMembers chatGroup={}", chatGroup);

        if (chatGroup == null) {
            return new GroupchatDetails(); // 返回一个空的 GroupchatDetails 对象
        }
        if (chatGroup.getStatus() == 1) {
            return new GroupchatDetails();
        }

        GroupchatDetails groupchatDetails = new GroupchatDetails();
        BeanUtils.copyProperties(chatGroup, groupchatDetails);

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<>();
        wrapper.eq("group_id", chatGroup.getId())
                .orderByAsc("create_time")
                .like(StringUtils.isNotBlank(param.getNickname()), "name_in_group", param.getNickname());
        List<ChatGroupUser> groupUserList = chatGroupUserMapper.selectList(wrapper);
        log.info("ChatGroupApi.AllGroupMembers List<ChatGroupUser>={}", groupUserList);

        if (groupUserList.isEmpty()) {
            return groupchatDetails;
        }
        List<Long> uids = groupUserList.stream()
                .map(ChatGroupUser::getUid)
                .collect(Collectors.toList());
        log.info("ChatGroupApi.groupUserList uids={}", uids);
//        List<Userinfo> userInfos = userinfoMapper.selectList(new QueryWrapper<Userinfo>().in("uid", uids));
        LinkedHashSet<Long> uidSet = new LinkedHashSet<>(uids);
        List<Userinfo> userInfos = userinfoMapper.selectList(new QueryWrapper<Userinfo>().in("uid", uidSet));

        for (Userinfo userInfo : userInfos) {
            Long uid = userInfo.getUid();

            QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uidBy).eq("related_uid", uid);
            UserContactBook userContactBook = userContactBookMapper.selectOne(bookQueryWrapper);
            if (Objects.nonNull(userContactBook)){
                if (!userInfo.getNickname().equals(userContactBook.getRemarkName())) {
                    userInfo.setNickname(userContactBook.getRemarkName());
                }
            }
            QueryWrapper<ChatGroupUser> wrapper1 = new QueryWrapper<ChatGroupUser>().eq("uid", uid).eq("group_id", param.getId());
            ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(wrapper1);
            if (Objects.nonNull(chatGroupUser)){
                if (StringUtils.isNotBlank(chatGroupUser.getNameInGroup())){
                    userInfo.setNickname(chatGroupUser.getNameInGroup());
                }
            }
        }
        groupchatDetails.setUserinfos(userInfos);
        return groupchatDetails;
    }


    @Override
    public int InspectionAuthority(Long uid, Long id) {
        QueryWrapper<ChatGroupUser> groupUserQueryWrapper = new QueryWrapper<>();
        groupUserQueryWrapper.eq("uid", uid);
        groupUserQueryWrapper.eq("group_id", id);
        ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(groupUserQueryWrapper);
        if (chatGroupUser == null || chatGroupUser.getRole() == 0) {
            return 0; // 没有权限或者用户不存在，直接返回
        }
        return 1;

    }


}
