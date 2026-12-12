package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.DateTimeConstant;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.common.utils.oss.util.OssUtil;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.ChatGroupReply;
import com.ruoyi.mixun.dto.business.GroupchatDetails;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.ChatGroupMsgNoticeMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.util.string.LimitedStringBuilder;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

import static com.ruoyi.mixun.util.QRCodeUtils.generateQRCode;


@Slf4j
@Api(tags = "群聊接口")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatGroupApi")
@RequestMapping("/mixun/api/chatGroup")
public class ChatGroupApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IChatGroupService chatGroupService;
    @Autowired
    private IChatGroupUserService chatGroupUserService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private OssUtil ossUtil;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private IChatGroupTagService chatGroupTagService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private IUserOnlineService userOnlineService;
    @Autowired
    private IChatUserListService chatUserListService;
    @Autowired
    private ChatGroupMsgNoticeMapper chatGroupMsgNoticeMapper;

    @ApiOperation("创建群聊")
    @PostMapping("/create")
    public Result<String> create(@RequestHeader Map<String, String> headers,
                               @RequestBody @Valid ChatGroupCreateParam param) {
        log.info("ChatGroupApi.create param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        List<Long> uidList = param.getUidList();

        if (Objects.nonNull(uidList)) {
            if (uidList.size() == 1) {
                return Result.failure("创建群聊至少需要 3 人！");
            }
            if (uidList.size() >= 100) {
                return Result.failure("创建群聊人数不能超过100人！");
            }
            if (uidList.contains(uid)){
                return Result.failure("创建群聊不能包含自己！");
            }
        }
        log.info("ChatGroupApi.create uidList={}", uidList);
//        检查uidList中uid是否都在群聊里，有没有一样的群
//        QueryWrapper<ChatGroupUser> queryWrapper = new QueryWrapper<>();
//        queryWrapper.in("uid", uidList);
//        List<ChatGroupUser> groupById = chatGroupUserService.list(queryWrapper);
//
//        for (ChatGroupUser chatGroupUser : groupById) {
//            Long groupId = chatGroupUser.getGroupId();
//            if (chatGroupUser.getRole() !=2){
//                continue;
//            }
//            QueryWrapper<ChatGroupUser> queryWrapper1 = new QueryWrapper<>();
//            queryWrapper1.eq("group_id",chatGroupUser.getGroupId());
//            long count = chatGroupUserService.count(queryWrapper);
//            if (count == uidList.size() +1){
//                return Result.success(chatGroupUser.getGroupId());
//            }
//        }

        QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<ChatGroup>().eq("leader_id", uid);
        List<ChatGroup> chatGroups = chatGroupService.list(chatGroupQueryWrapper);
        if (Objects.nonNull(chatGroups)){
            for (ChatGroup chatGroup : chatGroups) {
                Long groupId = chatGroup.getId();
                RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);

                boolean isOk = true;
                String groupIdString = groupId.toString();
                List<Object> list = map.get(groupIdString);
                log.info("redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP) list={}", list);
                for (Long l : uidList) {
                    if (Objects.nonNull(list)) {
                        boolean contains = list.stream().anyMatch(item -> item instanceof Long && ((Long) item).equals(l));
                        if (!contains) {
                            isOk = false;
                            break;
                        }
                    }
                }
                if (isOk) {
                    QueryWrapper<ChatGroupUser> queryWrapper1 = new QueryWrapper<>();
                    queryWrapper1.eq("group_id", groupId);
                    long count = chatGroupUserService.count(queryWrapper1);
                    if (count == uidList.size() + 1) {
                        return Result.success(groupId.toString());
                    }
                }
            }
        }

//        StringBuilder groupName = new StringBuilder();
        LimitedStringBuilder groupName = new LimitedStringBuilder(20);
        ChatGroup group = new ChatGroup();
        group.setLeaderId(uid);
        group.setCreateTime(DateUtils.getNowDate());
        chatGroupService.save(group);
        Long groupId = group.getId();
//        User user = userService.getById(uid);

        Userinfo userinfo = userinfoService.selectByUid(uid);
        ChatUserList chatUserList = new ChatUserList();
        chatUserList.setUid(uid);
        chatUserList.setGroupId(groupId);
        chatUserList.setUpdateTime(new Date());
        chatUserListService.save(chatUserList);

//        if (groupName.size() <=3){
//            groupName.add(userinfo.getNickname());
//        }
        groupName.append(userinfo.getNickname()).append("、");
        // 插入群组成员
        List<ChatGroupUser> groupUsers = new ArrayList<>();
        ChatGroupUser chatGroupUserLeader = new ChatGroupUser();
        chatGroupUserLeader.setGroupId(groupId);
        chatGroupUserLeader.setUid(uid);
        chatGroupUserLeader.setRole(2);
//        chatGroupUserLeader.setNameInGroup(userinfo.getNickname());
        groupUsers.add(chatGroupUserLeader);
        for (Long userId : uidList) {

            QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", userId);
            Userinfo userNum = userinfoService.getOne(userinfoQueryWrapper);
            ChatGroupUser groupUser = new ChatGroupUser();
            groupUser.setGroupId(groupId);
            groupUser.setUid(userId);
            groupUser.setRole(0);
            if (Objects.nonNull(userNum)) {
//                groupUser.setNameInGroup(userNum.getNickname());
//                if (groupName.size() <=3){
//                    groupName.add(userNum.getNickname());
//                }
                groupName.append(userNum.getNickname()).append("、");
            }
            groupUsers.add(groupUser);

            ChatUserList chatUserListOne = new ChatUserList();
            chatUserListOne.setUid(userId);
            chatUserListOne.setGroupId(groupId);
            chatUserListOne.setUpdateTime(new Date());
            chatUserListService.saveOrUpdate(chatUserListOne);
        }

        log.info("ChatGroupApi.create groupUsers={}", groupUsers);
        // 将List<ChatGroup>转换为Collection<ChatGroup>
        Collection<ChatGroupUser> groupCollection = Collections.unmodifiableCollection(groupUsers);
        chatGroupUserService.saveBatch(groupCollection);

//        String groupNameString = groupName.toString();
//        if (!groupName.isEmpty()) {
//            groupName.setLength(groupName.length() - 1);
//        }
        log.info("ChatGroupApi.create groupName={}", groupName.toString());
        groupName = groupName.deleteLastChar();
        log.info("ChatGroupApi.create groupName={}", groupName.toString());
        group.setGroupName(groupName.toString());
        group.setCreateTime(DateUtils.getNowDate());
        chatGroupService.updateById(group);

        // 将 uidList 转换为 List<Object>
        List<Object> uidObjectList = uidList.stream()
                .map(userId -> (Object) userId)
                .collect(Collectors.toList());
        uidObjectList.add(uid);
        String groupIdString = groupId.toString();
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        map.put(groupIdString, uidObjectList);
        return Result.success(groupId.toString());
    }

    @ApiOperation("修改群信息~~")
    @PostMapping("/update")
    public Result<Void> update(@RequestHeader Map<String, String> headers,
                               @RequestBody @Valid ChatGroupUpdateParam param) {
        log.info("ChatGroupApi.update param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

//        群主或管理员才可以修改
        int i = chatGroupService.InspectionAuthority(uid, param.getId());
        log.info("ChatGroupApi.update i={}", i);
        if (i > 0) {
            ChatGroup chatGroup = new ChatGroup();
            BeanUtil.copyProperties(param, chatGroup);
            Date now = new Date();
            chatGroup.setUpdateTime(now);
            boolean result = chatGroupService.updateById(chatGroup);
            if (!result) {
                return Result.failure("修改群信息失败");
            }
            return Result.success();
        }

        return Result.failure("群成员不能修改群资料！");
    }

    @ApiOperation("修改群头像")
    @PostMapping("/updateByIcon")
    public Result<Void> updateByIcon(@RequestHeader Map<String, String> headers,
                                     @RequestBody @Valid ChatGroupUpdateParam param) {
        log.info("ChatGroupApi.updateByIcon param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatGroup byId = chatGroupService.getById(param.getId());
        if (Objects.nonNull(byId) && Objects.isNull(byId.getIcon())) {
            ChatGroup chatGroup = new ChatGroup();
            BeanUtil.copyProperties(param, chatGroup);
            Date now = new Date();
            chatGroup.setUpdateTime(now);
            boolean result = chatGroupService.updateById(chatGroup);
            if (!result) {
                return Result.failure("修改群信息失败");
            }
            return Result.success();
        }
        return Result.success();
    }


    @ApiOperation("邀请用户进入群聊")
    @PostMapping("/inviteUserToGroup")
    public Result<Void> inviteUserToGroup(@RequestHeader Map<String, String> headers,
                                          @RequestBody @Valid ChatGroupInParam param) {
        log.info("ChatGroupApi.in param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(param.getGroupId());
        // 如果邀请人不在群聊列表中，则无法邀请被邀请人进入群聊
        if (null == chatGroupService.selectGroupUserByUidAndGroupId(chatGroupUser)) {
            return Result.failure("非群聊用户无法邀请其他用户");
        }
//        是否允许群员邀请进群
        ChatGroup byId = chatGroupService.getById(param.getGroupId());
        Integer allowInvite = byId.getAllowInvite();
        int i = chatGroupService.InspectionAuthority(uid, param.getGroupId());
        if (i == 0 && allowInvite == 1) {
            return Result.failure("群成员不能邀请其他用户进入群聊");
        }

//        TODO 优化使用redis计算群人数
//        群成员大于200个，管理员15个无法加入
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId());
        long count = chatGroupUserService.count(wrapper);
        if (count > 500) {
            if (byId.getGrade() < 2) {
                return Result.failure("群成员大于500个，请升级群聊后加入");
            }
        }
        if (count > 200) {
            if (byId.getGrade() < 1) {
                return Result.failure("群成员大于200个，请升级群聊后加入");
            }
        }

        List<Long> uidList = param.getUidList();
        Long l = uidList.get(0);
        QueryWrapper<ChatGroupUser> wrapper1 = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId()).eq("uid", l);
        if (chatGroupUserService.count(wrapper1) > 0){
            return Result.failure("该用户已加入群聊");
        }

        boolean result = chatGroupService.inviteUserToGroup(uidList, param.getGroupId());
        if (!result) {
            return Result.failure("邀请用户过程中出现错误");
        }
        return Result.success();
    }

    @ApiOperation("搜素-加入群聊")
    @PostMapping("/joinGroup")
    public Result<Void> joinGroup(@RequestHeader Map<String, String> headers,
                                  @RequestBody @Valid ChatGroupInParam1 param) {
        log.info("ChatGroupApi.joinGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long groupId = param.getGroupId();
        Long inviteUid = param.getInviteUid();
        ChatGroup byId = chatGroupService.getById(groupId);
        Long leaderId = byId.getLeaderId();

        Userinfo userinfo = userinfoService.selectByUid(uid);

//        TODO 优化使用redis计算群人数
//        群成员大于200个，管理员15个无法加入
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId());
        long count = chatGroupUserService.count(wrapper);
        if (count > 500) {
            if (byId.getGrade() < 2) {
                return Result.failure("群成员大于500个，请升级群聊后加入");
            }
        }
        if (count > 200) {
            if (byId.getGrade() < 1) {
                return Result.failure("群成员大于200个，请升级群聊后加入");
            }
        }

        QueryWrapper<ChatGroupUser> wrapper1 = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId()).eq("uid", inviteUid);
        if (chatGroupUserService.count(wrapper1) > 0){
            return Result.failure("该用户已加入群聊");
        }

//        User user = userService.getById(uid);
//        ChatGroupUser groupUser = new ChatGroupUser();
//        groupUser.setGroupId(groupId);
//        groupUser.setUid(uid);
//        groupUser.setRole(0);
//        groupUser.setNameInGroup(user.getNickname());
//        boolean result = chatGroupUserService.save(groupUser);
//        if (!result){
//            return Result.failure("邀请用户过程中出现错误");
//        }
//
//        // 将新加入群聊的聊天用户加入redis
//        String groupIdStr = groupId.toString();
//        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
//        List<Object> list = map.get(groupIdStr);
//        list.add(inviteUid);
//        map.put(groupIdStr, list);

        QueryWrapper<ChatGroupMsgNotice> noticeQueryWrapper = new QueryWrapper<ChatGroupMsgNotice>().eq("uid", leaderId).eq("related_uid", inviteUid).eq("group_id",param.getGroupId());
        ChatGroupMsgNotice chatGroupMsgNotice1 = chatGroupMsgNoticeMapper.selectOne(noticeQueryWrapper);
        if (Objects.nonNull(chatGroupMsgNotice1)) {
            chatGroupMsgNotice1.setUpdateTime(new Date());
            chatGroupMsgNoticeMapper.updateById(chatGroupMsgNotice1);
        } else {
            //Todo 进群通知
            ChatGroupMsgNotice chatGroupMsgNotice = new ChatGroupMsgNotice();
            chatGroupMsgNotice.setGroupId(groupId);
            chatGroupMsgNotice.setUid(leaderId);
            chatGroupMsgNotice.setRelatedUid(inviteUid);
            chatGroupMsgNotice.setRelatedName(userinfo.getNickname());
            chatGroupMsgNotice.setNoticeType(1);
            chatGroupMsgNoticeMapper.insert(chatGroupMsgNotice);
        }
        return Result.success();
    }

    @ApiOperation("加入群聊-群主处理")
    @PostMapping("/joinGroupHandles")
    public Result<Void> joinGroupHandles(@RequestHeader Map<String, String> headers,
                                         @RequestBody @Valid ChatGroupInHandlerParam param) {
        log.info("ChatGroupApi.joinGroupHandles param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long groupId = param.getGroupId();
        Long inviteUid = param.getInviteUid();
        Integer handle = param.getHandle();
        QueryWrapper<ChatGroupMsgNotice> msgNoticeQueryWrapper = new QueryWrapper<>();
        msgNoticeQueryWrapper.eq("group_id", groupId).eq("related_uid", inviteUid);
        ChatGroupMsgNotice chatGroupMsgNotice = chatGroupMsgNoticeMapper.selectOne(msgNoticeQueryWrapper);
        if (handle == 2) {
            chatGroupMsgNotice.setAddState(2);
            chatGroupMsgNoticeMapper.updateById(chatGroupMsgNotice);
            return Result.success();
        }
        User user = userService.getById(uid);

        chatGroupMsgNotice.setAddState(1);
        chatGroupMsgNoticeMapper.updateById(chatGroupMsgNotice);

        ChatGroupUser groupUser = new ChatGroupUser();
        groupUser.setGroupId(groupId);
        groupUser.setUid(inviteUid);
        groupUser.setRole(0);
        groupUser.setNameInGroup(user.getNickname());
        boolean result = chatGroupUserService.save(groupUser);
        if (!result) {
            return Result.failure("邀请用户过程中出现错误");
        }

        QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", inviteUid).eq("group_id", groupId);
        ChatUserList chatUserList1 = chatUserListService.getOne(userListQueryWrapper);
        if (Objects.nonNull(chatUserList1)) {
            chatUserList1.setUpdateTime(new Date());
            chatUserListService.updateById(chatUserList1);
        } else {
            ChatUserList chatUserList = new ChatUserList();
            chatUserList.setUid(inviteUid);
            chatUserList.setGroupId(groupId);
            chatUserList.setUpdateTime(new Date());
            chatUserListService.save(chatUserList);
        }

        // 将新加入群聊的聊天用户加入redis
        String groupIdStr = groupId.toString();
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        List<Object> list = map.get(groupIdStr);
        list.add(inviteUid);
        map.put(groupIdStr, list);

        return Result.success();
    }

    @ApiOperation("主动退出群聊")
    @PostMapping("/out")
    public Result<Void> out(@RequestHeader Map<String, String> headers,
                            @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.out param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long groupId = param.getId();


        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(groupId);
        boolean result = chatGroupService.quitGroup(chatGroupUser);
        if (!result) {
            return Result.failure("退出群聊失败");
        }
        ChatGroupMsgNotice chatGroupMsgNotice = new ChatGroupMsgNotice();
        chatGroupMsgNotice.setGroupId(groupId);
        chatGroupMsgNotice.setUid(uid);
        chatGroupMsgNotice.setNoticeType(2);
        chatGroupMsgNoticeMapper.insert(chatGroupMsgNotice);

        QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", uid).eq("group_id", groupId);
        chatUserListService.remove(userListQueryWrapper);

        return Result.success();
    }

    @ApiOperation("解散群聊")
    @PostMapping("/disband_group")
    public Result<Void> disband_group(@RequestHeader Map<String, String> headers,
                                      @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.disband_group param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long groupId = param.getId();

        // 解散群删除redis中的数据
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        List<Object> list = map.get(groupId.toString());
        list.forEach(userId -> {
            ChatGroupMsgNotice chatGroupMsgNotice = new ChatGroupMsgNotice();
            chatGroupMsgNotice.setGroupId(groupId);
            chatGroupMsgNotice.setUid((Long) userId);
            chatGroupMsgNotice.setNoticeType(3);
            chatGroupMsgNoticeMapper.insert(chatGroupMsgNotice);

            QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", userId).eq("group_id", groupId);
            chatUserListService.remove(userListQueryWrapper);
        });

        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(groupId);
        boolean result = chatGroupService.quitGroup(chatGroupUser);

        QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", uid).eq("group_id", groupId);
        chatUserListService.remove(userListQueryWrapper);
        if (!result) {
            return Result.failure("退出群聊失败");
        }
        return Result.success();
    }

    @ApiOperation("踢出群聊")
    @PostMapping("/kickOut")
    public Result<Void> kickOut(@RequestHeader Map<String, String> headers,
                                @RequestBody @Valid ChatGroupOutParam param) {
        log.info("ChatGroupApi.kickOut param={}", param);
        Long groupId = param.getGroupId();
        // 获取用户ID
        Long uid = userService.getUidByToken(getToken(headers));
        // 检查群聊用户是否存在
        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(groupId);
        ChatGroupUser groupUser = chatGroupService.selectGroupUserByUidAndGroupId(chatGroupUser);

        if (groupUser == null) {
            log.warn("ChatGroupApi.kickOut - User not found in group: uid={}, groupId={}", uid, groupId);
            return Result.failure("用户不在群聊中");
        }
        log.info("ChatGroupApi.kickOut groupUser={}", groupUser);

        // 执行踢出用户操作
        List<Long> uidList = param.getUidList();
        String message = chatGroupService.kickOutUserList(groupUser, uidList);
        // 返回结果
        if (!"操作成功".equals(message)) {
            return Result.failure(message);
        }

        // 推送消息
        uidList.forEach(userId -> {
            ChatGroupMsgNotice chatGroupMsgNotice = new ChatGroupMsgNotice();
            chatGroupMsgNotice.setGroupId(groupId);
            chatGroupMsgNotice.setUid(userId);
            chatGroupMsgNotice.setNoticeType(4);
            chatGroupMsgNoticeMapper.insert(chatGroupMsgNotice);

            QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", userId).eq("group_id", groupId);
            chatUserListService.remove(userListQueryWrapper);
        });
        return Result.success();
    }


    @ApiOperation("群聊id在线人数")
    @PostMapping("/circleOnlineUser")
    public Result<Integer> circleOnlineUser(@RequestHeader Map<String, String> headers,
                                            @RequestBody @Valid ChatGroupParam param) {
        log.info("ChatGroupApi.circleOnlineUser param={}", param);
        String groupId = param.getGroupId().toString();
//        获取圈子的id
        RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
        List<Object> uidList = map.get(groupId);
        int circleOnlineCount = 0;
        if (Objects.isNull(uidList)) {
            return Result.success(0);
        }
        // 判断用户是否在线--统计
        for (Object uid : uidList) {
            if (userOnlineService.isOnline(uid.toString())) {
                circleOnlineCount++;
            }
        }
        return Result.success(circleOnlineCount);
    }

    @ApiOperation("群成员备注群聊~")
    @PostMapping("/remarkGroup")
    public Result<Void> remarkGroup(@RequestHeader Map<String, String> headers,
                                    @RequestBody @Valid ChatGroupUserUpdateParam param) {
        log.info("ChatGroupApi.remarkGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(param.getGroupId());
        chatGroupUser.setRemark(param.getRemark());
        chatGroupUser.setNameInGroup(param.getNameInGroup());
        boolean result = chatGroupService.updateGroupUserRemark(chatGroupUser);
        if (!result) {
            return Result.failure("修改群聊备注失败");
        }
        return Result.success();
    }

    @ApiOperation("群成员修改昵称~")
    @PostMapping("/updateNameInGroup")
    public Result<Void> updateNameInGroup(@RequestHeader Map<String, String> headers,
                                          @RequestBody @Valid ChatGroupUserUpdateParam param) {
        log.info("ChatGroupApi.updateNameInGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        Userinfo userinfo = userinfoService.getOne(wrapper);
        if (Objects.nonNull(userinfo)) {
            if (userinfo.getMemberLevel() < 1) {
                return Result.failure("会员等级低于v1不能修改群聊昵称");
            }
        }
        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(param.getGroupId());
        chatGroupUser.setNameInGroup(param.getNameInGroup());
        boolean result = chatGroupService.updateGroupUserNameInGroup(chatGroupUser);
        if (!result) {
            return Result.failure("修改群聊昵称失败");
        }
        return Result.success();
    }

    @ApiOperation("我的群聊列表~")
    @PostMapping("/MyGroupList")
    public Result<List<ChatGroup>> myGroupList(@RequestHeader Map<String, String> headers,
                                               @RequestBody @Valid ChatGroupPageParam param) {
        log.info("ChatGroupApi.myGroupList param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        List<ChatGroup> myGroupList = chatGroupService.getMyGroupList(uidBy);
        log.info("ChatGroupApi.myGroupList myGroupList={}", myGroupList);
        if (null == myGroupList) {
            return Result.failure("获取我的群聊列表出错");
        }
        return Result.success(myGroupList);
    }


    @ApiOperation("显示所有群成员和搜素")
    @PostMapping("/AllGroupMembers")
    public Result<GroupchatDetails> AllGroupMembers(@RequestHeader Map<String, String> headers,
                                                    @RequestBody @Valid ChatGroupSearchParam param) {
        log.info("ChatGroupApi.AllGroupMembers param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        GroupchatDetails myGroupchatDetails = chatGroupService.AllGroupMembers(param, uidBy);
        if (ObjectUtil.isNull(myGroupchatDetails)) {
            return Result.failure("该群聊已解散！");
        }
        return Result.success(myGroupchatDetails);
    }

    @ApiOperation("查询所有群成员和搜素V2")
    @PostMapping("/AllGroupMembersSearchV2")
    public Result<GroupchatDetails> AllGroupMembersSearchV2(@RequestHeader Map<String, String> headers,
                                                            @RequestBody @Valid ChatGroupSearchParam param) {
        log.info("ChatGroupApi.AllGroupMembersSearchV2 param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        GroupchatDetails myGroupchatDetails = chatGroupService.AllGroupMembersSearch(param, uidBy);
//        if (ObjectUtil.isNull(myGroupchatDetails)) {
//            return Result.failure("该群聊已解散！");
//        }
//        return Result.success(myGroupchatDetails);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        GroupchatDetails myGroupchatDetails = chatGroupService.AllGroupMembers(param, uidBy);
        if (ObjectUtil.isNull(myGroupchatDetails)) {
            return Result.failure("该群聊已解散！");
        }
        return Result.success(myGroupchatDetails);
    }


    @ApiOperation("根据群id查询群聊")
    @PostMapping("/queryGroup")
    public Result<ChatGroupReply> queryGroup(@RequestHeader Map<String, String> headers,
                                             @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.queryGroup param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroup byId = chatGroupService.getById(param.getId());
        ChatGroupReply chatGroupReply = new ChatGroupReply();
        BeanUtil.copyProperties(byId, chatGroupReply);
        if (byId.getStatus() == 1) {
            return Result.failure("该群聊不存在！");
        }
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uidBy).eq("group_id", param.getId());
        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
        if (Objects.nonNull(groupUser)) {
            chatGroupReply.setNoDisturb(groupUser.getNoDisturb());
        }

        List<String> imgs = new ArrayList<>();
        QueryWrapper<ChatGroupUser> groupUserQueryWrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getId()).last("limit 9");
        List<ChatGroupUser> list = chatGroupUserService.list(groupUserQueryWrapper);
        for (ChatGroupUser chatGroupUser : list) {
            Long uid = chatGroupUser.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            String icon = "https://img.yxrl.cc/" + userinfo.getIcon();
            imgs.add(icon);
        }
        chatGroupReply.setImgs(imgs);

        QueryWrapper<ChatUserList> userListQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", uidBy).eq("group_id", param.getId()).eq("status", 0);
        ChatUserList chatUserList = chatUserListService.getOne(userListQueryWrapper);
        if (Objects.nonNull(chatUserList)) {
            chatGroupReply.setTopCondition(chatUserList.getTopCondition());
        }


        return Result.success(chatGroupReply);
    }

    @ApiOperation("查询是否是管理员")
    @PostMapping("/AdministratorOrNot")
    public Result<Boolean> AdministratorOrNot(@RequestHeader Map<String, String> headers,
                                              @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.AdministratorOrNot param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uidBy).eq("group_id", param.getId());
        ChatGroupUser chatGroupUser = chatGroupUserService.getOne(wrapper);
        if (Objects.nonNull(chatGroupUser)) {
            return Result.success(chatGroupUser.getRole() == 2);
        }
        return Result.failure("群聊不存在！");
    }


//    @ApiOperation("群聊二维码")
//    @PostMapping("/groupQRCode")
//    public String groupQRCode(@RequestHeader Map<String, String> headers,@RequestBody @Valid ChatGroupBaseParam param, HttpServletResponse response) throws IOException {
//        log.info("ChatGroupApi.groupQRCode param={}",param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        ChatGroup byId = chatGroupService.getById(param.getId());
//
//        InputStream inputStream = QRCodeGeneratorService.generateQRCode(byId.toString(), 200, 200);
//
//        String filename = DigestUtils.md5Hex(System.currentTimeMillis() + "") + ".png";
//        String imgUrl;
//        try {
//            //文件目录以年月日
//            String dayDir = DateUtil.format(new Date(), DateTimeConstant.DAY_PATTERN) + "/";
//            imgUrl = ossProperties.getImgDomain() + ossUtil.putObjectWithInputStream(ossProperties.getImgBucketName(), dayDir,
//                    inputStream, filename);
//        } catch (IOException e) {
//            log.error("二维码生成失败", e);
//            throw new CustomException("二维码生成失败，请联系平台客服人员");
//        }
//
//        return imgUrl;
//    }


    @ApiOperation("群聊二维码")
    @PostMapping("/groupQRCode")
    public Result<String> groupQRCode(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupBaseParam param, HttpServletResponse response) throws IOException {
        log.info("ChatGroupApi.groupQRCode param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroup byId = chatGroupService.getById(param.getId());
        String qrCodeUrl = byId.getQrCodeUrl();
        if (StringUtils.isNotBlank(qrCodeUrl)) {
            return Result.success(qrCodeUrl);
        }
        String jsonString = JSON.toJSONString(byId);
        InputStream inputStream = generateQRCode(jsonString, 100);
        String filename = DigestUtils.md5Hex(System.currentTimeMillis() + "") + ".png";
        String imgUrl;


        try {
            //文件目录以年月日
            String dayDir = DateUtil.format(new Date(), DateTimeConstant.DAY_PATTERN) + "/";
            imgUrl = ossProperties.getImgDomain() + ossUtil.putObjectWithInputStream(ossProperties.getImgBucketName(), dayDir,
                    inputStream, filename);
        } catch (IOException e) {
            log.error("二维码生成失败", e);
            throw new CustomException("二维码生成失败，请联系平台客服人员");
        }
        byId.setQrCodeUrl(imgUrl);
        chatGroupService.updateById(byId);

        return Result.success(imgUrl);
    }


    @ApiOperation("判断用户是否在群聊中")
    @PostMapping("/inOrNotInGroup")
    public Result<String> inOrNotInGroup(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.inOrNotInGroup param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uidBy).eq("group_id", param.getId());
        long count = chatGroupUserService.count(wrapper);
        if (count > 0) {
            return Result.success("true");
        } else {
            return Result.failure("false");
        }
    }


    @ApiOperation("群人数统计")
    @PostMapping("/headCount")
    public Result<String> headCount(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupBaseParam param) {
        log.info("ChatGroupApi.headCount param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getId());
        long count = chatGroupUserService.count(wrapper);
        return Result.success(String.valueOf(count));
    }


//    @ApiOperation("检查免打扰是否打开")
//    @PostMapping("/noDisturb")
//    public Result<Boolean> noDisturb(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupBaseParam param) {
//        log.info("ChatGroupApi.noDisturb param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uidBy).eq("group_id", param.getId());
//        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
//        if (Objects.nonNull(groupUser)) {
//            Integer noDisturb = groupUser.getNoDisturb();
//            if (noDisturb == 1) {
//                return Result.success(true);
//            } else {
//                return Result.success(false);
//            }
//        }
//        return Result.failure("群聊不存在");
//    }

    @ApiOperation("设置免打扰")
    @PostMapping("/setNoDisturb")
    public Result<Void> setNoDisturb(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupSetNoDisturbParam param) {
        log.info("ChatGroupApi.setNoDisturb param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("uid", uidBy).eq("group_id", param.getId());
        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
        if (Objects.nonNull(groupUser)) {
            groupUser.setNoDisturb(param.getNoDisturb());
            chatGroupUserService.updateById(groupUser);
            return Result.success();
        }
        return Result.failure("设置失败");
    }

    @ApiOperation("设置群员邀请进群")
    @PostMapping("/setGroupMembersInvite")
    public Result<Void> setGroupMembersInvite(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupSetInviteParam param) {
        log.info("ChatGroupApi.setGroupMembersInvite param={}", param);
        CommonParam commonParam = getCommonParam(headers);

        Long groupId = param.getId();
        Integer allowInvite = param.getAllowInvite();
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroup byId = chatGroupService.getById(groupId);
        if (Objects.nonNull(byId)) {
            byId.setAllowInvite(allowInvite);
            chatGroupService.updateById(byId);
        }
        return Result.success();
    }


    @ApiOperation("群标签添加")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader Map<String, String> headers, @RequestBody ChatGroupTagAddParam param) {
        log.info("ChatGroupApi.Tagadd param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatGroupTag chatGroupTag = new ChatGroupTag();
        BeanUtil.copyProperties(param, chatGroupTag);
        boolean b = chatGroupTagService.save(chatGroupTag);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("添加失败");
        }
    }

    /**
     * 查询表情包列表
     */
    @ApiOperation("群标签列表查询")
    @PostMapping("/list")
    public Result<List<ChatGroupTag>> list(@RequestHeader Map<String, String> headers, @RequestBody ChatGroupTagAddParam param) {
        log.info("ChatGroupApi.Taglist param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupTag> wrapper = new QueryWrapper<>();
        List<ChatGroupTag> list = chatGroupTagService.list(wrapper);
        wrapper.eq("group_id", param.getGroupId());
        chatGroupTagService.list(wrapper);
        return Result.success(list);
    }

    @ApiOperation("转让群")
    @PostMapping("/TransferGroup")
    public Result<Void> TransferGroup(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupTransferParam param) {
        log.info("ChatGroupApi.TransferGroup param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long groupId = param.getGroupId();
        Long uid = param.getUid();

        if (uidBy.equals(uid)) {
            return Result.failure("不能转让给自己");
        }

//        TODO 转让群待优化
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", groupId).eq("uid", uidBy).eq("role", 2);
        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
        if (ObjectUtil.isNull(groupUser)) return Result.failure("群主才能进行转让群操作");


        QueryWrapper<ChatGroupUser> wrapper1 = new QueryWrapper<ChatGroupUser>().eq("group_id", groupId).eq("uid", uidBy).or().eq("uid", uid);
        chatGroupUserService.remove(wrapper1);


        ChatGroupUser chatGroupUser = new ChatGroupUser();
        chatGroupUser.setUid(uid);
        chatGroupUser.setGroupId(groupId);
        chatGroupUser.setRole(2);
        chatGroupUserService.save(chatGroupUser);

        ChatGroupUser chatGroupUser1 = new ChatGroupUser();
        chatGroupUser1.setUid(uidBy);
        chatGroupUser1.setGroupId(groupId);
        chatGroupUserService.save(chatGroupUser1);

        ChatGroup byId = chatGroupService.getById(groupId);
        byId.setLeaderId(uid);
        chatGroupService.updateById(byId);
        return Result.success();
    }

//
//    @ApiOperation("升级群")
//    @PostMapping("/RankGroup")
//    public Result<Void> RankGroup(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupTransferParam param) {
//        log.info("ChatGroupApi.RankGroup param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId()).eq("uid", uidBy).eq("role", 2);
//        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
//        if (ObjectUtil.isNull(groupUser)) return Result.failure("群主才能进行升级群操作");
//        //        v6可升级3个群
//        Userinfo userinfo = userinfoService.selectByUid(uidBy);
//        Integer memberLevel = userinfo.getMemberLevel();
//        if (memberLevel >= 6) {
//            QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<>();
//            chatGroupQueryWrapper.eq("leader_id", uidBy);
//            chatGroupQueryWrapper.eq("grade", 1);
//            if (chatGroupService.count(chatGroupQueryWrapper) >= 3) {
//                return Result.failure("v6可升级的群数量已达上限");
//            }
//
//            QueryWrapper<ChatGroup> chatGroupWrapper = new QueryWrapper<ChatGroup>().eq("id", param.getGroupId()).eq("leader_id", uidBy);
//            ChatGroup chatGroup = chatGroupService.getOne(chatGroupWrapper);
//            if (ObjectUtil.isNull(chatGroup)) return Result.failure("该群不存在");
//            chatGroup.setGrade(1);
//            chatGroupService.updateById(chatGroup);
//            return Result.success();
//        }
////        TODO 消耗200积分
//        try {
//            userWalletBalanceService.aggregatePayment(uidBy, 200, "升级群消费", 7);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
//
//        QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<ChatGroup>().eq("id", param.getGroupId()).eq("leader_id", uidBy);
//        ChatGroup chatGroup = chatGroupService.getOne(chatGroupQueryWrapper);
//        if (ObjectUtil.isNull(chatGroup)) return Result.failure("该群不存在");
//        chatGroup.setGrade(1);
//        chatGroupService.updateById(chatGroup);
//        return Result.success();
//    }

    @ApiOperation("升级群-会员")
    @PostMapping("/RankGroupMember")
    public Result<Void> RankGroupMember(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupTransferParam param) {
        log.info("ChatGroupApi.RankGroup param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId()).eq("uid", uidBy).eq("role", 2);
        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
        if (ObjectUtil.isNull(groupUser)) return Result.failure("群主才能进行升级群操作");
        //        v6可升级3个群
        QueryWrapper<ChatGroup> chatGroupWrapper = new QueryWrapper<ChatGroup>().eq("id", param.getGroupId()).eq("leader_id", uidBy);
        ChatGroup chatGroup = chatGroupService.getOne(chatGroupWrapper);
        if (ObjectUtil.isNull(chatGroup)) return Result.failure("该群不存在");
        Integer grade = chatGroup.getGrade();
        if (Objects.nonNull(grade) && grade > 0) {
            return Result.failure("该群已升级");
        }
        chatGroup.setGrade(1);
        chatGroupService.updateById(chatGroup);

        Userinfo userinfo = userinfoService.selectByUid(uidBy);
        Integer times = userinfo.getMemberTimes();
        if (Objects.nonNull(times) && times > 0) {
            userinfo.setMemberTimes(times - 1);
            userinfoService.updateById(userinfo);
        } else {
            return Result.failure("会员次数不足！");
        }
        return Result.success();
    }

    @ApiOperation("升级群-密币")
    @PostMapping("/RankGroup")
    public Result<Void> RankGroupMoney(@RequestHeader Map<String, String> headers, @RequestBody @Valid ChatGroupTransferParam param) throws InterruptedException {
        log.info("ChatGroupApi.RankGroup param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<ChatGroupUser>().eq("group_id", param.getGroupId()).eq("uid", uidBy).eq("role", 2);
        ChatGroupUser groupUser = chatGroupUserService.getOne(wrapper);
        if (ObjectUtil.isNull(groupUser)) return Result.failure("群主才能进行升级群操作");

//        TODO 消耗200积分
        Integer aggregated = userWalletBalanceService.aggregatePayment(uidBy, 200, "升级群消费", 7);
        if (aggregated > 0){
            QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<ChatGroup>().eq("id", param.getGroupId()).eq("leader_id", uidBy);
            ChatGroup chatGroup = chatGroupService.getOne(chatGroupQueryWrapper);
            if (ObjectUtil.isNull(chatGroup)) return Result.failure("该群不存在");
            Integer grade = chatGroup.getGrade();
            if (Objects.nonNull(grade) && grade > 0) {
                return Result.failure("该群已升级");
            }
            chatGroup.setGrade(1);
            chatGroupService.updateById(chatGroup);
            return Result.success();
        }else {
            return Result.failure("账户余额不足，请充值！");
        }
    }


    @ApiOperation("查看会员次数")
    @PostMapping("/viewNumbers")
    public Result<Integer> viewNumbers(@RequestHeader Map<String, String> headers) {
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        Integer numbers = 0;
        Userinfo userinfo = userinfoService.selectByUid(uidBy);
        Integer memberLevel = userinfo.getMemberLevel();
        if (memberLevel >= 6) {
            numbers = 3;


            Integer times = userinfo.getMemberTimes();
//            QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<>();
//            chatGroupQueryWrapper.eq("leader_id", uidBy);
//            chatGroupQueryWrapper.eq("grade", 1);
//            long count = chatGroupService.count(chatGroupQueryWrapper);
            numbers = numbers - times;
        }
        return Result.success(numbers);
    }


}
