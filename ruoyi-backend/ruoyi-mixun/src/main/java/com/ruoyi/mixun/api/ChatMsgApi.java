package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.MessageSyncListReply;
import com.ruoyi.mixun.mapper.ChatCircleHighMsgRemarkMapper;
import com.ruoyi.mixun.mapper.UserRemarkGroupMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RMap;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Date;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j
@Api(tags = "圈子聊天消息")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatMsgApi")
@RequestMapping("/mixun/api/chatMsg")
public class ChatMsgApi extends BaseApi {
    @Autowired
    private IUserService userService;
    @Autowired
    private IMessageSyncService messageSyncService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private com.ruoyi.mixun.chat.websocket.MixunSocketHandler socketPresence;
    @Autowired
    private IUserMessageLikesService userMessageLikesService;
    @Autowired
    private UserRemarkGroupMapper userRemarkGroupMapper;
    @Autowired
    private IChatCircleCommentService chatCircleCommentService;
    @Autowired
    private ChatCircleHighMsgRemarkMapper chatCircleHighMsgRemarkMapper;
    @Autowired
    private IChatCircleLikeShareService chatCircleLikeShareService;


//    private static Logger log2 = Logger.getLogger("ALLACTION");
    private static final Logger log2 = LoggerFactory.getLogger("ALLACTION");


    @ApiOperation("私聊消息（发给我的未读私聊消息）")
    @PostMapping("/privateChatPage")
    public Result<List<MessageSyncListReply>> privateChatPage(@RequestHeader Map<String, String> headers,
                                                              @RequestBody @Valid ChatMsgPageParam param) {
        log.info("ChatMsgApi.privateChatPage param={}", param);
//        获取参数、token
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        MessageSync messageSync = new MessageSync();
        BeanUtil.copyProperties(param, messageSync);
//        1、查询发给我的，类型是文字消息
        messageSync.setToUid(uidBy);//发给我的
        messageSync.setChatType(1l);
        List<MessageSync> page = messageSyncService.getPagePrivateChat(messageSync, param.getPage(), param.getSize());

        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
//           2、 在消息基础上，加上用户信息
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
//                3、给一个默认的头像
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            userinfo.setPhone(null);
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
//        Long fromUid = param.getFromUid();
//        if (Objects.nonNull(fromUid)) {
//            //标识已读
//            LambdaUpdateWrapper<MessageSync> updateWrapper = Wrappers.lambdaUpdate();
//            updateWrapper.eq(MessageSync::getToUid, uidBy);
//            updateWrapper.eq(MessageSync::getFromUid, param.getFromUid());
//            updateWrapper.set(MessageSync::getIsUnread, 0);
//            messageSyncService.update(updateWrapper);
//        }
//        log2.info("业务日志打印测试~~~");
//        log2.info("ChatMsgApi.privateChatPage param={} list={}", param,list);
        return Result.success(list);
    }

    @ApiOperation("获取私聊未读消息")
    @PostMapping("/privateUnreadPage")
    public Result<List<MessageSyncListReply>> privateUnreadPage(@RequestHeader Map<String, String> headers,
                                                                @RequestBody @Valid PageParamRequest param) {
        log.info("ChatMsgApi.privateUnreadPage param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        MessageSync messageSync = new MessageSync();
        messageSync.setToUid(uidBy);//发给我的
        messageSync.setChatType(1l);
        List<MessageSync> page = messageSyncService.getUnreadPrivateMsgPage(messageSync, param.getPage(), param.getSize());
//       扩展用户信息
        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("获取私聊历史消息")
    @PostMapping("/privateHistory")
    public Result<List<MessageSyncListReply>> privateHistory(@RequestHeader Map<String, String> headers,
                                                                @RequestBody @Valid privateDateParam param) {
        log.info("ChatMsgApi.privateUnreadPage param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        Long fromId = param.getFromId();
        Date msgTime = param.getMsgTime();
        Integer page1 = param.getPage();
        Integer size = param.getSize();


        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<MessageSync>()
                .eq("from_uid", fromId)
                .eq("to_uid", uidBy)
                .eq("chat_type", 1)
                .lt("msg_time", msgTime)
                .orderByDesc("msg_time");
        List<MessageSync> page = messageSyncService.page(new Page<>(page1, size), messageSyncQueryWrapper).getRecords();

//       扩展用户信息
        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            userinfo.setPhone("");
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }

    @ApiOperation("获取私聊历史消息-MaxId")
    @PostMapping("/privateHistoryMaxId")
    public Result<List<MessageSyncListReply>> privateHistoryMaxId(@RequestHeader Map<String, String> headers,
                                                             @RequestBody @Valid privateMaxIdParam param) {
        log.info("ChatMsgApi.privateHistoryMaxId param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long fromId = param.getFromId();
//        Date msgTime = param.getMsgTime();
        Long id = param.getId();
        Integer page1 = param.getPage();
        Integer size = param.getSize();

        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<MessageSync>()
                .eq("from_uid", fromId)
                .eq("to_uid", uidBy)
                .eq("chat_type", 1)
                .lt("id", id)
                .orderByDesc("id");
        List<MessageSync> page = messageSyncService.page(new Page<>(page1, size), messageSyncQueryWrapper).getRecords();

//       扩展用户信息
        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            userinfo.setPhone("");
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }

//    @ApiOperation("读消息")
//    @PostMapping("/readMsg")
//    public Result<Boolean> readMsg(@RequestHeader Map<String, String> headers,
//                                   @RequestBody @Valid IdParam param) {
//        log.info("ChatMsgApi.readMsg param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        Long id = param.getId();
//        log2.info("ChatMsgApi.readMsg param={}", id);
//        MessageSync byId = messageSyncService.getById(id);
//        log2.info("ChatMsgApi.readMsg msg={}", byId);
//
//        LambdaUpdateWrapper<MessageSync> updateWrapper = Wrappers.lambdaUpdate();
//        updateWrapper.le(MessageSync::getId, id);
//        updateWrapper.eq(MessageSync::getFromUid, byId.getFromUid());
//        updateWrapper.eq(MessageSync::getToUid, uidBy);
//        updateWrapper.set(MessageSync::getIsUnread, 0);
//        return Result.success(messageSyncService.update(updateWrapper));
//    }

    @ApiOperation("读消息")
    @PostMapping("/readMsg")
    public Result<Boolean> readMsg(@RequestHeader Map<String, String> headers,
                                   @RequestBody @Valid ChatMsgSendParam param) {
        log.info("ChatMsgApi.readMsg param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long id = param.getId();
        Long fromUid = param.getFromUid();
        if (Objects.nonNull(fromUid)){
//            log2.info("ChatMsgApi.readMsg param={}", id);
//            MessageSync byId = messageSyncService.getById(id);
//            log2.info("ChatMsgApi.readMsg msg={}", byId);
            LambdaUpdateWrapper<MessageSync> updateWrapper = Wrappers.lambdaUpdate();
//        updateWrapper.le(MessageSync::getId, id);
            updateWrapper.eq(MessageSync::getFromUid, fromUid);
            updateWrapper.eq(MessageSync::getToUid, uidBy);
            updateWrapper.set(MessageSync::getIsUnread, 0);
            return Result.success(messageSyncService.update(updateWrapper));
        }else {
            MessageSync byId = messageSyncService.getById(id);
            log2.info("ChatMsgApi.readMsg msg={}", byId);

            LambdaUpdateWrapper<MessageSync> updateWrapper = Wrappers.lambdaUpdate();
//        updateWrapper.le(MessageSync::getId, id);
            updateWrapper.eq(MessageSync::getFromUid, byId.getFromUid());
            updateWrapper.eq(MessageSync::getToUid, uidBy);
            updateWrapper.set(MessageSync::getIsUnread, 0);
            return Result.success(messageSyncService.update(updateWrapper));
        }
    }


    @ApiOperation("未读消息总数-私聊+群聊")
    @PostMapping("/privateChatUnreadMsgCount")
    public Result<Long> privateChatUnreadMsgCount(@RequestHeader Map<String, String> headers) {
        log.info("ChatMsgApi.privateChatUnreadMsgCount");
        log2.info("ChatMsgApi.privateChatUnreadMsgCount");
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        查询用户Uid、IsUnread为未读的count
        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(MessageSync::getToUid, uidBy);
        queryWrapper.eq(MessageSync::getIsUnread, 1);
//        log.info("Unread message count getUnreadPrivateMsgPage 在ChatMsgApi文件");
        long count = messageSyncService.count(queryWrapper);

        QueryWrapper<UserRemarkGroup> remarkGroupQueryWrapper = new QueryWrapper<UserRemarkGroup>().eq("uid", uidBy);
        List<UserRemarkGroup> userRemarkGroups = userRemarkGroupMapper.selectList(remarkGroupQueryWrapper);
        for (UserRemarkGroup userRemarkGroup : userRemarkGroups) {
            Integer unread = userRemarkGroup.getUnread();
            if (unread > 0){
                count += unread;
            }
        }
        log2.info("Unread message count未读 ={}",count);
        return Result.success(count);
    }


//    @ApiOperation("消息标识已读")
//    @PostMapping("/readMsg")
//    public Result<Void> readMsg(@RequestHeader Map<String, String> headers,
//                                @RequestBody @Valid ChatMsgReadParam param) throws Exception {
//        log.info("ChatMsgApi.readMsg param={}", param);
//
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//
//        return Result.success();
//    }


//    @ApiOperation("群聊消息")
//    @PostMapping("/groupChatPage")
//    public Result<List<MessageSyncListReply>> groupChatPage(@RequestHeader Map<String, String> headers,
//                                                            @RequestBody @Valid ChatGroupMsgPageParam param) {
//        log.info("ChatMsgApi.groupChatPage param={}", param);
//
//        CommonParam commonParam = getCommonParam(headers);
////        查询聊天类型为2--群聊
//        MessageSync messageSync = new MessageSync();
//        BeanUtil.copyProperties(param, messageSync);
//        messageSync.setChatType(2l);
//        List<MessageSync> page = messageSyncService.getPage(messageSync, param.getPage(), param.getSize());
//        List<MessageSyncListReply> list = Lists.newArrayList();
////        扩展用户信息
//        for (MessageSync sync : page) {
//            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
//            BeanUtil.copyProperties(sync, messageSyncListReply);
//            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            messageSyncListReply.setUserinfo(userinfo);
//            list.add(messageSyncListReply);
//        }
//        return Result.success(list);
//    }
//
//    @ApiOperation("搜索群聊消息")
//    @PostMapping("/searchGroupMessages")
//    public Result<List<MessageSyncListReply>> searchGroupMessages(@RequestHeader Map<String, String> headers,
//                                                            @RequestBody @Valid SearchGroupMessagesParam param) {
//        log.info("ChatMsgApi.searchGroupMessages param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        List<MessageSync> page = messageSyncService.searchGroupMessages(uidBy,param);
//        List<MessageSyncListReply> list = Lists.newArrayList();
////        扩展用户信息
//        for (MessageSync sync : page) {
//            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
//            BeanUtil.copyProperties(sync, messageSyncListReply);
//            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            messageSyncListReply.setUserinfo(userinfo);
//            list.add(messageSyncListReply);
//        }
//        return Result.success(list);
//    }




    @ApiOperation("高赞消息(有点赞的)")
    @PostMapping("/broadcastChatPage")
    public Result<List<MessageSyncListReply>> broadcastChatPage(@RequestHeader Map<String, String> headers,
                                                                @RequestBody @Valid ChatMsgGaoZanPageParam param) {
        log.info("ChatMsgApi.broadcastChatPage param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long groupId = param.getGroupId();
        Integer page1 = param.getPage();
        Integer size = param.getSize();

////        查询点赞数大于1
//        MessageSync messageSync = new MessageSync();
//        BeanUtil.copyProperties(param, messageSync);
////        messageSync.setChatType(param.getChatType());
//        messageSync.setLikeNum(1);
//        List<MessageSync> page = messageSyncService.getPage(messageSync, param.getPage(), param.getSize());

        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<>();
        messageSyncQueryWrapper.eq("group_id",groupId).eq("chat_type",4).ge("like_num",1).orderByDesc("like_num");
        List<MessageSync> page = messageSyncService.page(new Page<>(page1, size), messageSyncQueryWrapper).getRecords();

        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }

    @ApiOperation("高赞消息-点赞评论")
    @PostMapping("/broadcastChatPageV2")
    public Result<List<MessageSyncListReply>> broadcastChatPageV2(@RequestHeader Map<String, String> headers,
                                                                @RequestBody @Valid ChatMsgGaoZanPageParam param) {
        log.info("ChatMsgApi.broadcastChatPageV2 param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long groupId = param.getGroupId();
        Integer page1 = param.getPage();
        Integer size = param.getSize();

        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<>();
        messageSyncQueryWrapper.eq("group_id",groupId).eq("chat_type",4).orderByDesc("like_num");
        List<MessageSync> page = messageSyncService.page(new Page<>(page1, size), messageSyncQueryWrapper).getRecords();

        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("删除高赞消息")
    @PostMapping("/deleteHighMessage")
    public Result<Void> deleteHighMessage(@RequestHeader Map<String, String> headers,
                                          @RequestBody @Valid ChatMsgLikeParam param) {
        log.info("ChatMsgApi.deleteHighMessage param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));

        String msgId = param.getMsgId();
        MessageSync messageSync = messageSyncService.getByMsgId(msgId);
//        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<MessageSync>().eq("msg_id", msgId);
//        MessageSync messageSync = messageSyncService.getOne(messageSyncQueryWrapper);
        if (Objects.nonNull(messageSync)) {
            if (!uidBy.equals(messageSync.getFromUid())){
                return Result.failure("只能删除自己的消息");
            }
        }
        int i = messageSyncService.deleteHighMessage(msgId);
        if (i > 0) {
            return Result.success();
        }
        return Result.failure("删除失败");
    }

    @ApiOperation("高赞消息发起评论")
    @PostMapping("/comment")
    public Result<Void> comment(@RequestHeader Map<String, String> headers,
                                @RequestBody @Valid ChatCircleCommentParam param) {
        log.info("ChatMsgApi.comment param={}", param);
        String content = param.getCommentContent();
        Long uid = userService.getUidByToken(getToken(headers));
        // 保存评论表 1点赞 2评论
        ChatCircleComment chatCircleComment = new ChatCircleComment();
        BeanUtil.copyProperties(param, chatCircleComment);
        chatCircleComment.setUid(uid);
        chatCircleComment.setType(2);
        boolean save = chatCircleCommentService.save(chatCircleComment);
        if (save) {
//            评论数加1
            QueryWrapper<ChatCircleHighMsgRemark> remarkQueryWrapper = new QueryWrapper<ChatCircleHighMsgRemark>().eq("msg_id", param.getMsgId());
            ChatCircleHighMsgRemark chatCircleHighMsgRemark = chatCircleHighMsgRemarkMapper.selectOne(remarkQueryWrapper);
            chatCircleHighMsgRemark.setCommentNum(chatCircleHighMsgRemark.getCommentNum() + 1);
            chatCircleHighMsgRemarkMapper.updateById(chatCircleHighMsgRemark);
        }
        return Result.success();
    }

    @ApiOperation("点赞、分享高赞消息")
    @PostMapping("/likeShare")
    public Result<Void> likeShare(@RequestHeader Map<String, String> headers,
                                  @RequestBody @Valid ChatCircleMsgShareParam param) throws InterruptedException {
        log.info("ChatMsgApi.likeShare param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uid = userService.getUidByToken(getToken(headers));
        Long msgId = param.getMsgId();

//        操作类型 1点赞 2分享 3取消点赞
        Integer type = param.getType();
        if (type.equals(1)) {
//            1、查看是否有点赞记录
            QueryWrapper<ChatCircleLikeShare> likeShareQueryWrapper = new QueryWrapper<ChatCircleLikeShare>().eq("msg_id", msgId).eq("type",1).eq("uid", uid);
            long count = chatCircleLikeShareService.count(likeShareQueryWrapper);
            if (count > 0) {
                return Result.failure("已点赞");
            }
            ChatCircleLikeShare nearbyTalkLikeShare = new ChatCircleLikeShare();
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setMsgId(String.valueOf(msgId));
            nearbyTalkLikeShare.setType(1);
            boolean save = chatCircleLikeShareService.save(nearbyTalkLikeShare);

            if (save) {
//                修改说说表 点赞数+1
                QueryWrapper<ChatCircleHighMsgRemark> remarkQueryWrapper = new QueryWrapper<ChatCircleHighMsgRemark>().eq("msg_id", msgId);
                ChatCircleHighMsgRemark chatCircleHighMsgRemark = chatCircleHighMsgRemarkMapper.selectOne(remarkQueryWrapper);
                chatCircleHighMsgRemark.setLikeNum(chatCircleHighMsgRemark.getLikeNum() + 1);
                chatCircleHighMsgRemarkMapper.updateById(chatCircleHighMsgRemark);
            }
//            eventTrackLogService.insert(uid, "nearby_talk_page", EventTypeEnum.agree_key, commonParam);
        } else if (type.equals(2)) {
//            2分享
            ChatCircleLikeShare nearbyTalkLikeShare = new ChatCircleLikeShare();

            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setMsgId(String.valueOf(msgId));
            nearbyTalkLikeShare.setType(2);
            boolean save = chatCircleLikeShareService.save(nearbyTalkLikeShare);
            if (save) {
                QueryWrapper<ChatCircleHighMsgRemark> remarkQueryWrapper = new QueryWrapper<ChatCircleHighMsgRemark>().eq("msg_id", msgId);
                ChatCircleHighMsgRemark chatCircleHighMsgRemark = chatCircleHighMsgRemarkMapper.selectOne(remarkQueryWrapper);
                chatCircleHighMsgRemark.setShareNum(chatCircleHighMsgRemark.getShareNum() + 1);
                chatCircleHighMsgRemarkMapper.updateById(chatCircleHighMsgRemark);
            }
        } else {
            //取消点赞
            QueryWrapper<ChatCircleLikeShare> likeShareQueryWrapper = new QueryWrapper<ChatCircleLikeShare>().eq("msg_id", msgId).eq("type",1).eq("uid", uid);
            chatCircleLikeShareService.remove(likeShareQueryWrapper);

            QueryWrapper<ChatCircleHighMsgRemark> remarkQueryWrapper = new QueryWrapper<ChatCircleHighMsgRemark>().eq("msg_id", msgId);
            ChatCircleHighMsgRemark chatCircleHighMsgRemark = chatCircleHighMsgRemarkMapper.selectOne(remarkQueryWrapper);
            chatCircleHighMsgRemark.setLikeNum(chatCircleHighMsgRemark.getLikeNum() - 1);
            chatCircleHighMsgRemarkMapper.updateById(chatCircleHighMsgRemark);
        }
        return Result.success();
    }

    @ApiOperation("点赞高赞消息的评论")
    @PostMapping("/likeMsgComment")
    public Result<Void> likeMsgComment(@RequestHeader Map<String, String> headers,
                                       @RequestBody @Valid ChatCircleLikeCommentParam param) {
        log.info("ChatMsgApi.likeMsgComment param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long commentId = param.getCommentId();
        Integer type = param.getType();

        if (type.equals(1)) {
            //点赞
            QueryWrapper<ChatCircleLikeShare> likeShareQueryWrapper = new QueryWrapper<ChatCircleLikeShare>().eq("comment_id", commentId).eq("type",1).eq("uid", uid);
            long count = chatCircleLikeShareService.count(likeShareQueryWrapper);
            if (count > 0) {
                return Result.failure("已点赞");
            }
            ChatCircleLikeShare nearbyTalkLikeShare = new ChatCircleLikeShare();
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setCommentId(commentId);
            nearbyTalkLikeShare.setType(1);
            boolean save = chatCircleLikeShareService.save(nearbyTalkLikeShare);

            if (save) {
                //更新评论总点赞数
                ChatCircleComment byId = chatCircleCommentService.getById(commentId);
                byId.setLikeNum(byId.getLikeNum() + 1);
                byId.setType(1);
                chatCircleCommentService.updateById(byId);
            }
//            eventTrackLogService.insert(uid, "nearby_talk_page", EventTypeEnum.agree_key, commonParam);
        } else if (type.equals(2)) {
            //分享评论
//            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
//            BeanUtil.copyProperties(param, nearbyTalkLikeShare);
//            nearbyTalkLikeShare.setUid(uid);
//            boolean save = nearbyTalkLikeShareService.save(nearbyTalkLikeShare);
//            if (save) {
//                //todo 增加评论的评论数
//
//            }
        } else {
            //取消点赞
            QueryWrapper<ChatCircleLikeShare> likeShareQueryWrapper = new QueryWrapper<ChatCircleLikeShare>().eq("comment_id", commentId).eq("type",1).eq("uid", uid);
            chatCircleLikeShareService.remove(likeShareQueryWrapper);

            ChatCircleComment byId = chatCircleCommentService.getById(commentId);
            byId.setLikeNum(byId.getLikeNum() - 1);
            byId.setType(1);
            chatCircleCommentService.updateById(byId);

        }
        return Result.success();
    }



    @ApiOperation("高赞消息评论列表")
    @PostMapping("/msgCommentList")
    public Result<List<ChatCircleComment>> msgCommentList(@RequestHeader Map<String, String> headers,
                                                       @RequestBody ChatCirclePageParam param) {
        log.info("ChatMsgApi.msgCommentList param={}", param);

        Integer page = param.getPage();
        Integer size = param.getSize();

        QueryWrapper<ChatCircleComment> chatCircleCommentQueryWrapper = new QueryWrapper<ChatCircleComment>().orderByDesc("create_time");
        List<ChatCircleComment> commentList = chatCircleCommentService.page(new Page<>(page, size), chatCircleCommentQueryWrapper).getRecords();
        return Result.success(commentList);
    }

    @ApiOperation("高赞消息评论删除")
    @PostMapping("/msgCommentDel")
    public Result<Void> msgCommentDel(@RequestHeader Map<String, String> headers,
                                   @RequestBody @Valid NearbyTalkCommentDelParam param) {
        log.info("ChatMsgApi.msgCommentDel param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        ChatCircleComment chatCircleComment = chatCircleCommentService.getById(param.getId());
        if (Objects.isNull(chatCircleComment)) {
            return Result.failure("评论不存在");
        }
        QueryWrapper<ChatCircleComment> chatCircleCommentQueryWrapper = new QueryWrapper<ChatCircleComment>().eq("id", param.getId()).eq("uid", uid);
        chatCircleCommentService.remove(chatCircleCommentQueryWrapper);

        String msgId = chatCircleComment.getMsgId();
        if (StringUtils.isNotBlank(msgId)) {
            QueryWrapper<ChatCircleHighMsgRemark> remarkQueryWrapper = new QueryWrapper<ChatCircleHighMsgRemark>().eq("msg_id", msgId);
            ChatCircleHighMsgRemark chatCircleHighMsgRemark = chatCircleHighMsgRemarkMapper.selectOne(remarkQueryWrapper);
            chatCircleHighMsgRemark.setLikeNum(chatCircleHighMsgRemark.getLikeNum() - 1);
           chatCircleHighMsgRemarkMapper.updateById(chatCircleHighMsgRemark);
       }
        return Result.success();
    }






    @ApiOperation("圈子聊消息")
    @PostMapping("/circleChatPage")
    public Result<List<MessageSyncListReply>> circleChatPage(@RequestHeader Map<String, String> headers,
                                                             @RequestBody @Valid ChatGroupMsgPageParam param) {
        log.info("ChatMsgApi.circleChatPage param={}", param);
        CommonParam commonParam = getCommonParam(headers);

        MessageSync messageSync = new MessageSync();
        BeanUtil.copyProperties(param, messageSync);
        messageSync.setChatType(4l);
        List<MessageSync> page = messageSyncService.getPage(messageSync, param.getPage(), param.getSize());
        List<MessageSyncListReply> list = Lists.newArrayList();
        for (MessageSync sync : page) {
            MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
            BeanUtil.copyProperties(sync, messageSyncListReply);
            Userinfo userinfo = userinfoService.selectByUid(sync.getFromUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            messageSyncListReply.setUserinfo(userinfo);
            list.add(messageSyncListReply);
        }
        return Result.success(list);
    }



    @ApiOperation("点赞圈子消息")
    @PostMapping("/likeMsg")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> likeMsg(@RequestHeader Map<String, String> headers,
                                @RequestBody @Valid ChatMsgLikeParam param) throws Exception {
        Long uid = userService.getUidByToken(getToken(headers));
        if (uid == null || param.getMsgId() == null || param.getMsgId().isBlank()) return Result.failure("消息参数无效");
        // 同一条消息的点赞以消息行串行化；不将公开圈的退出等同于历史不可见。
        MessageSync message = messageSyncService.getOne(new QueryWrapper<MessageSync>()
                .eq("msg_id", param.getMsgId()).last("FOR UPDATE"));
        if (message == null || !Long.valueOf(4L).equals(message.getChatType())) return Result.failure("圈子消息不存在");
        if (uid.equals(message.getFromUid())) return Result.failure("不能点赞自己的消息");
        if (!userMessageLikesService.list(new QueryWrapper<UserMessageLikes>().eq("uid", uid)
                .eq("message_id", param.getMsgId()).last("FOR UPDATE")).isEmpty()) return Result.failure("不能重复点赞");
        UserMessageLikes like = new UserMessageLikes(); like.setMessageId(param.getMsgId());
        like.setUid(uid); like.setCircleId(message.getGroupId()); like.setCreateTime(new Date());
        if (!userMessageLikesService.save(like)) throw new IllegalStateException("圈子点赞记录保存失败");
        if (!messageSyncService.update(new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<MessageSync>()
                .eq("id", message.getId()).setSql("like_num = COALESCE(like_num, 0) + 1")))
            throw new IllegalStateException("圈子点赞计数更新失败");
        return Result.success();
    }


    @ApiOperation("消息详情")
    @PostMapping("/detail")
    public Result<MessageSyncListReply> detail(@RequestHeader Map<String, String> headers,
                                               @RequestBody @Valid ChatMsgLikeParam param) {
        log.info("ChatMsgApi.detail param={}", param);

        MessageSync messageSync = messageSyncService.getByMsgId(param.getMsgId());
        if (Objects.isNull(messageSync)) {
            return Result.failure("消息不存在");
        }
        MessageSyncListReply messageSyncListReply = new MessageSyncListReply();
        BeanUtil.copyProperties(messageSync, messageSyncListReply);
        Userinfo userinfo = userinfoService.selectByUid(messageSync.getFromUid());
        if (Objects.nonNull(userinfo)) {
            if (!userinfo.getIcon().startsWith("http"))
                userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
        }
        messageSyncListReply.setUserinfo(userinfo);
        return Result.success(messageSyncListReply);
    }


    @ApiOperation("上报经纬度(1分钟上报一次)")
    @PostMapping("/pushPosition")
    public Result<Void> pushPosition(@RequestHeader Map<String, String> headers,
                                     @RequestBody @Valid ChatPositionParam param) throws Exception {
        log.info("ChatMsgApi.pushPosition param={}", param);
//        前端传递经玮度，后端保存
        Long uidBy = userService.getUidByToken(getToken(headers));
        RMapCache<Long, String> mapCache = redissonClient.getMapCache(RedisKeys.USER_LONGLATITUDE_MAP);
        mapCache.put(uidBy, param.getLongitude() + "," + param.getLatitude(), 60L, TimeUnit.SECONDS);
        return Result.success();
    }


//    @ApiOperation("上报定位区域数(1分钟上报一次)")
//    @PostMapping("/pushPositionAreaCode")
//    public Result<Void> pushPositionAreaCode(@RequestHeader Map<String, String> headers,
//                                     @RequestBody @Valid ChatPositionAreaCodeParam param) throws Exception {
//        log.info("ChatMsgApi.pushPositionAreaCode param={}", param);
//
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        RMapCache<Long, String> mapCache = redissonClient.getMapCache(RedisKeys.USER_POSITION_AREA_CODE_MAP);
//        mapCache.put(param.getAreaCode(), param.getLongitude() + "," + param.getLatitude(), 60L, TimeUnit.SECONDS);
//        return Result.success();
//    }


    @ApiOperation("圈子房间id在线人数")
    @PostMapping("/circleOnlineUser")
    public Result<Integer> circleOnlineUser(@RequestHeader Map<String, String> headers,
                                            @RequestBody @Valid ChatGroupParam param) {
        RMap<String, List<String>> map = redissonClient.getMap(RedisKeys.CIRCLE_ID_USER_ID_MAP);
        return Result.success(countOnlineMembers(map.get(param.getGroupId().toString())));
    }

    @ApiOperation("附近房间id在线人数")
    @PostMapping("/nearbyOnlineUser")
    public Result<Integer> nearbyOnlineUser(@RequestHeader Map<String, String> headers,
                                            @RequestBody @Valid ChatGroupParam param) {
        RMap<String, List<String>> map = redissonClient.getMap(RedisKeys.NEARBY_ID_USER_ID_MAP);
        return Result.success(countOnlineMembers(map.get(param.getGroupId().toString())));
    }

    private int countOnlineMembers(List<String> members) {
        if(members==null || members.isEmpty())return 0;
        Set<Long> unique=new HashSet<>();
        for(String member:members) {
            if(member==null)continue;
            try { long uid=Long.parseLong(member);if(uid>0)unique.add(uid); }
            catch(NumberFormatException ignored) { /* 遗留无效成员不是在线会员。 */ }
        }
        int count=0;for(Long uid:unique)if(socketPresence.isOnline(uid))count++;
        return count;
    }


//    私聊重点消息
    @ApiOperation("私聊重点消息")
    @PostMapping("/privateChatKeyPoint")
    public Result<Void> privateChatKeyPoint(@RequestHeader Map<String, String> headers,
                                                                       @RequestBody @Valid ChatKeyPointParam param) {
        log.info("ChatMsgApi.privateChatKeyPoint param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));

        String msgId = param.getMsgId();
        Integer keyPoint = param.getKeyPoint();
        QueryWrapper<MessageSync> messageSyncQueryWrapper = new QueryWrapper<MessageSync>().eq("msg_id", msgId);
        MessageSync one = messageSyncService.getOne(messageSyncQueryWrapper);
        if(Objects.nonNull(one)){
            one.setKeyPoint(keyPoint);
            messageSyncService.updateById(one);
        }

        return Result.success();
    }


    @ApiOperation("私聊重点消息列表")
    @PostMapping("/privateChatKeyPointList")
    public Result<List<MessageSync>> privateChatKeyPointList(@RequestHeader Map<String, String> headers,@RequestBody @Valid FollowIdParam param) {
        log.info("ChatMsgApi.privateChatKeyPointList param");
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long uid = param.getUid();

        QueryWrapper<MessageSync> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("key_point", 1)
                .and(wrapper -> wrapper
                        .eq("from_uid", uidBy).eq("to_uid", uid)
                        .or()
                        .eq("from_uid", uid).eq("to_uid", uidBy)
                );
        List<MessageSync> list = messageSyncService.list(queryWrapper);
        return Result.success(list);
    }


}
