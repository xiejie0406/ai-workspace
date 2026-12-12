package com.ruoyi.mixun.api;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.model.ChatGroupMessage;
import com.ruoyi.mixun.model.UserRemarkGroup;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.business.ChatGroupMessageListReply;
import com.ruoyi.mixun.mapper.UserRemarkGroupMapper;
import com.ruoyi.mixun.service.business.IChatGroupMessageService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@Slf4j
@Api(tags = "群聊消息相关接口")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatGroupMessageApi")
@RequestMapping("/mixun/api/ChatGroupMessage")
public class ChatGroupMessageApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IChatGroupMessageService chatGroupMessageService;
    @Autowired
    private UserRemarkGroupMapper userRemarkGroupMapper;
    @Autowired
    private OssProperties ossProperties;

    /**
     * 群聊消息列表
     */
    @ApiOperation("群聊消息")
    @PostMapping("/groupChatPage")
    public Result<List<ChatGroupMessageListReply>> groupChatPage(@RequestHeader Map<String, String> headers,
                                                             @RequestBody @Valid ChatGroupMsgPageParam1 param) {
        log.info("ChatGroupMessageApi.groupChatPage param={}", param);
        CommonParam commonParam = getCommonParam(headers);

        List<ChatGroupMessage> page = chatGroupMessageService.getPage(param);
        List<ChatGroupMessageListReply> list = Lists.newArrayList();
        for (ChatGroupMessage sync : page) {
            ChatGroupMessageListReply chatGroupMessageListReply = new ChatGroupMessageListReply();
            BeanUtil.copyProperties(sync, chatGroupMessageListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            chatGroupMessageListReply.setUserinfo(userinfo);
            list.add(chatGroupMessageListReply);
        }
        return Result.success(list);
    }

    @ApiOperation("群聊未读消息")
    @PostMapping("/groupUnreadPagePage")
    public Result<List<ChatGroupMessageListReply>> groupUnreadPagePage(@RequestHeader Map<String, String> headers,
                                                                 @RequestBody @Valid ChatGroupMsgPageParam2 param) {
        log.info("ChatGroupMessageApi.groupUnreadPagePage param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long groupId = param.getGroupId();
//        Integer page1 = param.getPage();
//        Integer size = param.getSize();

        QueryWrapper<UserRemarkGroup> userRemarkGroupQueryWrapper = new QueryWrapper<UserRemarkGroup>().eq("uid", uidBy).eq("group_id", groupId);
        UserRemarkGroup userRemarkGroup = userRemarkGroupMapper.selectOne(userRemarkGroupQueryWrapper);
        Integer unread =0;
        if (Objects.nonNull(userRemarkGroup)){
            unread = userRemarkGroup.getUnread();
        }

        QueryWrapper<ChatGroupMessage> chatGroupMessageQueryWrapper = new QueryWrapper<>();
        chatGroupMessageQueryWrapper.eq("group_id", groupId)
                .ne("from_uid", uidBy)
                .orderByDesc("create_time");

        List<ChatGroupMessage> page = chatGroupMessageService.page(new Page<>(1, unread), chatGroupMessageQueryWrapper).getRecords();

        List<ChatGroupMessageListReply> list = Lists.newArrayList();
        for (ChatGroupMessage sync : page) {
            ChatGroupMessageListReply chatGroupMessageListReply = new ChatGroupMessageListReply();
            BeanUtil.copyProperties(sync, chatGroupMessageListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            userinfo.setPhone(null);
            chatGroupMessageListReply.setUserinfo(userinfo);
            list.add(chatGroupMessageListReply);
        }
        return Result.success(list);
    }

    @ApiOperation("群聊历史消息")
    @PostMapping("/groupHistoryPagePage")
    public Result<List<ChatGroupMessageListReply>> groupHistoryPagePage(@RequestHeader Map<String, String> headers,
                                                                       @RequestBody @Valid privateGroupDateParam param) {
        log.info("ChatGroupMessageApi.groupHistoryPagePage param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long groupId = param.getGroupId();
        Long id = param.getId();

        Integer page1 = param.getPage();
        Integer size = param.getSize();

        QueryWrapper<ChatGroupMessage> chatGroupMessageQueryWrapper = new QueryWrapper<>();
        chatGroupMessageQueryWrapper.eq("group_id", groupId)
                .lt("id",id)
                .orderByDesc("id");

        List<ChatGroupMessage> page = chatGroupMessageService.page(new Page<>(page1, size), chatGroupMessageQueryWrapper).getRecords();

        List<ChatGroupMessageListReply> list = Lists.newArrayList();
        for (ChatGroupMessage sync : page) {
            ChatGroupMessageListReply chatGroupMessageListReply = new ChatGroupMessageListReply();
            BeanUtil.copyProperties(sync, chatGroupMessageListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            userinfo.setPhone(null);
            chatGroupMessageListReply.setUserinfo(userinfo);
            list.add(chatGroupMessageListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("搜索群聊消息")
    @PostMapping("/searchGroupMessages")
    public Result<List<ChatGroupMessageListReply>> searchGroupMessages(@RequestHeader Map<String, String> headers,
                                                                  @RequestBody @Valid SearchGroupMessagesParam param) {
        log.info("ChatGroupMessageApi.searchGroupMessages param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        List<ChatGroupMessage> page = chatGroupMessageService.searchGroupMessages(uidBy,param);
        List<ChatGroupMessageListReply> list = Lists.newArrayList();
//        扩展用户信息
        for (ChatGroupMessage sync : page) {
            ChatGroupMessageListReply chatGroupMessageListReply = new ChatGroupMessageListReply();
            BeanUtil.copyProperties(sync, chatGroupMessageListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            chatGroupMessageListReply.setUserinfo(userinfo);
            list.add(chatGroupMessageListReply);
        }
        return Result.success(list);
    }



    @ApiOperation("群聊重点消息")
    @PostMapping("/chatGroupChatKeyPoint")
    public Result<Void> chatGroupChatKeyPoint(@RequestHeader Map<String, String> headers,
                                            @RequestBody @Valid ChatKeyPointParam param) {
        log.info("ChatGroupMessageApi.chatGroupChatKeyPoint param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));

        String msgId = param.getMsgId();
        Integer keyPoint = param.getKeyPoint();
        QueryWrapper<ChatGroupMessage> messageSyncQueryWrapper = new QueryWrapper<ChatGroupMessage>().eq("msg_id", msgId);

        ChatGroupMessage one = chatGroupMessageService.getOne(messageSyncQueryWrapper);
        if(Objects.nonNull(one)){
            one.setKeyPoint(keyPoint);
            chatGroupMessageService.updateById(one);
        }
        return Result.success();
    }

//
//    @ApiOperation("群聊重点消息列表")
//    @PostMapping("/chatGroupChatKeyPointList")
//    public Result<List<ChatGroupMessage>> chatGroupChatKeyPointList(@RequestHeader Map<String, String> headers,@RequestBody @Valid FollowIdParam param) {
//        log.info("ChatGroupMessageApi.chatGroupChatKeyPointList param");
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        Long uid = param.getUid();
//
//        QueryWrapper<ChatGroupMessage> queryWrapper = new QueryWrapper<>();
//        queryWrapper.eq("key_point", 1)
//                .and(wrapper -> wrapper
//                        .eq("from_uid", uidBy).eq("to_uid", uid)
//                        .or()
//                        .eq("from_uid", uid).eq("to_uid", uidBy)
//                );
//        List<ChatGroupMessage> list = chatGroupMessageService.list(queryWrapper);
//        return Result.success(list);
//    }

}

