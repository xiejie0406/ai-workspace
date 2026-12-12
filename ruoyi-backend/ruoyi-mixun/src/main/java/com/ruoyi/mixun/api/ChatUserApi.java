package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.ChatUserBlacklistReply;
import com.ruoyi.mixun.dto.business.ChatUserListReply;
import com.ruoyi.mixun.dto.business.PrivateGroupChatListReply;
import com.ruoyi.mixun.mapper.UserRemarkGroupMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;

@Slf4j
@Api(tags = "聊天用户")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatUserApi")
@RequestMapping("/mixun/api/chatUser")
public class ChatUserApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private IChatUserListService chatUserListService;
    @Autowired
    private IMessageSyncService messageSyncService;
    @Autowired
    private IChatUserBlacklistService chatUserBlacklistService;
    @Autowired
    private IChatGroupService chatGroupService;
    @Autowired
    private UserRemarkGroupMapper userRemarkGroupMapper;
    @Autowired
    private IUserContactBookService userContactBookService;
    @Autowired
    private INearbyTalkService nearbyTalkService;

    private static final Logger log2 = LoggerFactory.getLogger("ALLACTION");
    @ApiOperation("聊天用户列表")
    @PostMapping("/list")
    public Result<List<ChatUserListReply>> list(@RequestHeader Map<String, String> headers,
                                                @RequestBody @Valid ChatUserPageParam param) {
        log.info("ChatUserApi.list param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatUserList chatUserList = new ChatUserList();
        BeanUtil.copyProperties(param, chatUserList);
        chatUserList.setUid(uidBy);
//        是否删除 1是0否
        chatUserList.setStatus(0);
        List<ChatUserList> list = chatUserListService.getPage(chatUserList, param.getPage(), param.getSize());
        log.info("ChatUserApi.list List<ChatUserList> ={}", list);
        List<ChatUserListReply> chatUserListReplies = Lists.newArrayList();
        for (ChatUserList userList : list) {
            ChatUserListReply chatUserListReply = new ChatUserListReply();
            BeanUtil.copyProperties(userList, chatUserListReply);
            Userinfo userinfo = userinfoService.selectByUid(userList.getRelatedUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            chatUserListReply.setUserinfo(userinfo);
            //发给我的未读数
            chatUserListReply.setUnreadNum(0);
            MessageSync messageSync = new MessageSync();
            messageSync.setFromUid(userList.getRelatedUid());
            messageSync.setToUid(uidBy);
            messageSync.setIsUnread(1);
            List<MessageSync> messageSyncs = messageSyncService.selectMessageSyncList(messageSync);
            if (Objects.nonNull(messageSyncs)) {
                chatUserListReply.setUnreadNum(messageSyncs.size());
            }
            chatUserListReplies.add(chatUserListReply);
        }
        return Result.success(chatUserListReplies);
    }


    @ApiOperation("私聊+ 群聊列表查询")
    @PostMapping("/privateGroupChatList")
    public Result<List<PrivateGroupChatListReply>> privateGroupChatList(@RequestHeader Map<String, String> headers,
                                                                        @RequestBody @Valid ChatUserPageParam param) {
        log.info("ChatUserApi privateGroupChatList={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        ChatUserList chatUserList = new ChatUserList();
        BeanUtil.copyProperties(param, chatUserList);
        chatUserList.setUid(uidBy);
//        是否删除 1是0否
        chatUserList.setStatus(0);
        List<ChatUserList> list = chatUserListService.getPageByAll(chatUserList, param.getPage(), param.getSize());
        log.info("ChatUserApi List<ChatUserList> ={}", list);
        List<PrivateGroupChatListReply> chatUserListReplies = Lists.newArrayList();
        Integer unreadCount = 0;
        for (ChatUserList userList : list) {
            Long groupId = userList.getGroupId();
            PrivateGroupChatListReply chatUserListReply = new PrivateGroupChatListReply();
            BeanUtil.copyProperties(userList, chatUserListReply);
            if (Objects.isNull(groupId)) {
                Userinfo userinfo = userinfoService.selectByUid(userList.getRelatedUid());
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                chatUserListReply.setUserinfo(userinfo);
                //发给我的未读数
                chatUserListReply.setUnreadNum(0);
                MessageSync messageSync = new MessageSync();
                messageSync.setFromUid(userList.getRelatedUid());
                messageSync.setToUid(uidBy);
                messageSync.setIsUnread(1);
                List<MessageSync> messageSyncs = messageSyncService.selectMessageSyncList(messageSync);
                if (Objects.nonNull(messageSyncs)) {
                    int size = messageSyncs.size();
                    chatUserListReply.setUnreadNum(size);
                    if (size > 0) {
                        unreadCount += size;
                    }
                }
            } else {
//                QueryWrapper<ChatGroup> groupQueryWrapper = new QueryWrapper<ChatGroup>().eq("groupId", groupId);
//                ChatGroup chatGroup = chatGroupService.getOne(groupQueryWrapper);
                ChatGroup chatGroup = chatGroupService.getById(groupId);
                Userinfo userinfo = new Userinfo();
                if (Objects.nonNull(chatGroup)) {
                    if (StringUtils.isNotBlank(chatGroup.getIcon())) {
                        if (!chatGroup.getIcon().startsWith("http")) {
                            userinfo.setIcon("https://img.yxrl.cc/prod/common/avatar.png");
                        } else {
                            userinfo.setIcon(chatGroup.getIcon());
                        }
                    } else {
                        userinfo.setIcon("https://img.yxrl.cc/prod/common/avatar.png");
                    }
                    if (StringUtils.isBlank(chatGroup.getGroupName())) {
                        userinfo.setNickname("群聊");
                    } else {
                        userinfo.setNickname(chatGroup.getGroupName());
                    }
                }
                chatUserListReply.setUserinfo(userinfo);
                //发给我的未读数
                chatUserListReply.setUnreadNum(0);
                QueryWrapper<UserRemarkGroup> remarkGroupQueryWrapper = new QueryWrapper<UserRemarkGroup>().eq("uid", uidBy).eq("group_id", groupId);
                UserRemarkGroup one = userRemarkGroupMapper.selectOne(remarkGroupQueryWrapper);
                if (Objects.nonNull(one)) {
                    Integer unread = one.getUnread();
                    chatUserListReply.setUnreadNum(unread);
                    if (unread > 0) {
                        unreadCount += unread;
                    }
                }
            }
            chatUserListReplies.add(chatUserListReply);
        }
        LinkedList<PrivateGroupChatListReply> privateGroupChatListReplies = new LinkedList<>(chatUserListReplies);
        for (int i = chatUserListReplies.size() - 1; i >= 0; i--) {
            PrivateGroupChatListReply chatUserListReply = chatUserListReplies.get(i);
            if (Objects.nonNull(chatUserListReply)) {
                if (Objects.nonNull(chatUserListReply.getTopCondition())) {
                    if (chatUserListReply.getTopCondition() == 1) {
                        privateGroupChatListReplies.remove(chatUserListReply);
                        privateGroupChatListReplies.addFirst(chatUserListReply);
                    }
                }
            }
        }
        return Result.success(privateGroupChatListReplies);
    }

    @ApiOperation("添加置顶")
    @PostMapping("/AddTopMessage")
    public Result<Void> AddTopMessage(@RequestHeader Map<String, String> headers,
                                           @RequestBody ChatUserListTopParam param) throws Exception {
        log.info("ChatUserApi.AddTopMessage param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long relatedUid = param.getRelatedUid();
        Long groupId = param.getGroupId();
        Integer topCondition = param.getTopCondition();

        ChatUserList chatUserList = new ChatUserList();
        chatUserList.setUid(uid);
        chatUserList.setRelatedUid(relatedUid);
        chatUserList.setGroupId(groupId);
        chatUserList.setStatus(0);

        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getGroupId()), ChatUserList::getGroupId, chatUserList.getGroupId());
        queryWrapper.orderByDesc(ChatUserList::getUpdateTime);
        List<ChatUserList> list = chatUserListService.list(queryWrapper);

        if (CollUtil.isEmpty(list)) {
            return Result.failure("该联系人不存在或者已被拉黑！");
        }
        ChatUserList chatUserList1 = list.get(0);
        chatUserList1.setTopCondition(topCondition);
        chatUserList1.setUpdateTime(new Date());
        chatUserListService.updateById(chatUserList1);
        return Result.success();
    }

    @ApiOperation("读群消息")
    @PostMapping("/readGroupMessage")
    public Result<Void> readGroupMessage(@RequestHeader Map<String, String> headers,
                                      @RequestBody ChatGroupIdParam param) throws Exception {
        log.info("ChatUserApi.AddTopMessage param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long groupId = param.getGroupId();
        log2.info("ChatUserApi.readGroupMessage读群消息 uid={},groupId={}", uid, groupId);

        QueryWrapper<UserRemarkGroup> remarkGroupQueryWrapper = new QueryWrapper<UserRemarkGroup>().eq("uid", uid).eq("group_id", groupId);
        UserRemarkGroup one = userRemarkGroupMapper.selectOne(remarkGroupQueryWrapper);
        if (Objects.nonNull(one)) {
            one.setUnread(0);
            userRemarkGroupMapper.updateById(one);
        }
        return Result.success();
    }


    @ApiOperation("聊天用户备注名~")
    @PostMapping("/chatUserRemarkName")
    public Result<Void> chatUserRemarkName(@RequestHeader Map<String, String> headers,
                                           @RequestBody @Valid ChatUserRemarkNameSaveParam param) throws Exception {
        log.info("ChatUserApi.chatUserRemarkName param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long relatedUid = param.getRelatedUid();
        ChatUserList chatUserList = new ChatUserList();
        chatUserList.setUid(uid);
        chatUserList.setRelatedUid(relatedUid);
        chatUserList.setStatus(0);
        List<ChatUserList> list = chatUserListService.getList(chatUserList);
        if (CollUtil.isEmpty(list)) {
            return Result.failure("该联系人不存在或者已被拉黑！");
        }
        ChatUserList chatUserList1 = list.get(0);
        chatUserList1.setRemarkName(param.getRemarkName());
        chatUserListService.updateById(chatUserList1);

        QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        wrapper.eq("related_uid", relatedUid);
        UserContactBook contactBook = userContactBookService.getOne(wrapper);
        if (Objects.nonNull(contactBook)) {
            contactBook.setRemarkName(param.getRemarkName());
            contactBook.setUpdateTime(new Date());
            boolean b = userContactBookService.updateById(contactBook);
        }
        return Result.success();
    }


//    @ApiOperation("删除用户好友记录~")
//    @PostMapping("/remove")
//    public Result<Void> remove(@RequestHeader Map<String, String> headers,
//                               @RequestBody @Valid ChatUserDelParam param) {
//        log.info("ChatUserApi.remove param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        LambdaUpdateWrapper<ChatUserList> updateWrapper = Wrappers.lambdaUpdate();
//        updateWrapper.eq(ChatUserList::getUid, uidBy);
//        updateWrapper.eq(ChatUserList::getRelatedUid, param.getRelatedUid());
//        updateWrapper.set(ChatUserList::getStatus, 1);
//        chatUserListService.update(updateWrapper);
//        return Result.success();
//    }

    @ApiOperation("删除用户好友记录或群记录")
    @PostMapping("/remove")
    public Result<Void> remove(@RequestHeader Map<String, String> headers,
                               @RequestBody @Valid ChatUserDelParam param) {
        log.info("ChatUserApi.remove param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long relatedUid = param.getRelatedUid();
        Long groupId = param.getGroupId();

        if (Objects.nonNull(relatedUid)){
            LambdaUpdateWrapper<ChatUserList> updateWrapper = Wrappers.lambdaUpdate();
            updateWrapper.eq(ChatUserList::getUid, uidBy);
            updateWrapper.eq(ChatUserList::getRelatedUid, relatedUid);
            updateWrapper.set(ChatUserList::getStatus, 1);
            chatUserListService.update(updateWrapper);
        }

        if (Objects.nonNull(groupId)){
            LambdaUpdateWrapper<ChatUserList> updateWrapper = Wrappers.lambdaUpdate();
            updateWrapper.eq(ChatUserList::getUid, uidBy);
            updateWrapper.eq(ChatUserList::getGroupId, groupId);
            updateWrapper.set(ChatUserList::getStatus, 1);
            chatUserListService.update(updateWrapper);
        }
        return Result.success();
    }


    @ApiOperation("屏蔽某人~")
    @PostMapping("/chatUserBlacklistSave")
    public Result<Void> chatUserBlacklistSave(@RequestHeader Map<String, String> headers,
                                              @RequestBody @Valid ChatUserBlacklistSaveParam param) throws Exception {
        log.info("ChatUserApi.chatUserBlacklistSave param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatUserBlacklist chatUserBlacklist = new ChatUserBlacklist();
        chatUserBlacklist.setUid(uid);
        BeanUtil.copyProperties(param, chatUserBlacklist);

        // 判断数据库是否已存在数据,如已存在数据则只更新数据而不进行插入数据
        // 不进行检查会导致重复插入数据库,进而黑名单出现bug
        List<ChatUserBlacklist> list = chatUserBlacklistService.getList(chatUserBlacklist);
        if (CollUtil.isNotEmpty(list)) {
            ChatUserBlacklist chatUserBlacklist1 = list.get(0);
            chatUserBlacklist1.setStatus(0);
            chatUserBlacklistService.updateById(chatUserBlacklist1);
            return Result.success();
        }

        chatUserBlacklistService.save(chatUserBlacklist);
        return Result.success();
    }


    @ApiOperation("屏蔽某人删减")
    @PostMapping("/chatUserBlacklistRemove")
    public Result<Void> chatUserBlacklistRemove(@RequestHeader Map<String, String> headers,
                                                @RequestBody @Valid ChatUserBlacklistSaveParam param) throws Exception {
        log.info("ChatUserApi.chatUserBlacklistRemove param={}", param);

        Long uid = userService.getUidByToken(getToken(headers));
        Long relatedUid = param.getRelatedUid();
        ChatUserBlacklist chatUserBlacklist = new ChatUserBlacklist();
        chatUserBlacklist.setUid(uid);
        chatUserBlacklist.setRelatedUid(relatedUid);
        List<ChatUserBlacklist> list = chatUserBlacklistService.getList(chatUserBlacklist);
        if (CollUtil.isEmpty(list)) {
            return Result.success();
        }
        ChatUserBlacklist chatUserBlacklist1 = list.get(0);
//        修改状态为已删除
        chatUserBlacklist1.setStatus(1);
        chatUserBlacklist1.setUpdateTime(new Date());
        chatUserBlacklistService.saveOrUpdate(chatUserBlacklist1);
        return Result.success();
    }


    @ApiOperation("聊天屏蔽用户列表")
    @PostMapping("/blacklist")
    public Result<List<ChatUserBlacklistReply>> blacklist(@RequestHeader Map<String, String> headers,
                                                          @RequestBody @Valid ChatUserPageParam param) {
        log.info("ChatUserApi.blacklist param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatUserBlacklist chatUserBlacklist = new ChatUserBlacklist();
        chatUserBlacklist.setUid(uid);
        chatUserBlacklist.setStatus(0);
        List<ChatUserBlacklist> list = chatUserBlacklistService.getPage(chatUserBlacklist, param.getPage(), param.getSize());
        List<ChatUserBlacklistReply> chatUserListReplies = Lists.newArrayList();
        for (ChatUserBlacklist userList : list) {
            ChatUserBlacklistReply chatUserListReply = new ChatUserBlacklistReply();
            BeanUtil.copyProperties(userList, chatUserListReply);
            Userinfo userinfo = userinfoService.selectByUid(userList.getRelatedUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            chatUserListReply.setUserinfo(userinfo);
            chatUserListReplies.add(chatUserListReply);
        }
        return Result.success(chatUserListReplies);
    }

}
