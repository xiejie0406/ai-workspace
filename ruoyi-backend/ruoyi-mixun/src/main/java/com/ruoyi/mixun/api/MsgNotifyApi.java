package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.ChatGroup;
import com.ruoyi.mixun.model.ChatGroupMsgNotice;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.NearbyTalkReward;
import com.ruoyi.mixun.dto.business.GroupMessageListReply;
import com.ruoyi.mixun.dto.business.MsgNotifyListReply;
import com.ruoyi.mixun.dto.business.NearbyTalkRewardReply;
import com.ruoyi.mixun.mapper.ChatGroupMsgNoticeMapper;
import com.ruoyi.mixun.service.business.IChatGroupService;
import com.ruoyi.mixun.service.business.IMsgNotifyService;
import com.ruoyi.mixun.service.business.INearbyTalkRewardService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.vo.business.NearbyTalkMsgRewardPageParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Api(tags = "消息通知")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.MsgNotifyApi")
@RequestMapping("/mixun/api/msgNotify")
public class MsgNotifyApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IMsgNotifyService msgNotifyService;
    @Autowired
    private INearbyTalkRewardService nearbyTalkRewardService;
    @Autowired
    private ChatGroupMsgNoticeMapper chatGroupMsgNoticeMapper;
    @Autowired
    private IChatGroupService chatGroupService;

    @ApiOperation("我的系统消息列表")
    @PostMapping("/list")
    public Result<MsgNotifyListReply> list(@RequestHeader Map<String, String> headers) {
        log.info("MsgNotifyApi.list 消息列表");
        Long uid = userService.getUidByToken(getToken(headers));

        MsgNotifyListReply msgNotifyListReply = new MsgNotifyListReply();
        Boolean isUnRead = false;
        List<MsgNotify> msgNotifies = msgNotifyService.selectMsgNotifyListByUid(uid);
        for (MsgNotify msgNotify : msgNotifies) {
            Integer isRead = msgNotify.getIsRead();
            if (isRead.equals(0)) {
                isUnRead = true;
                break;
            }
        }
        msgNotifyListReply.setIsUnRead(isUnRead);
        msgNotifyListReply.setMsgNotifyList(msgNotifies);
        return Result.success(msgNotifyListReply);
    }

    @ApiOperation("已读所有消息")
    @PostMapping("/readAll")
    public Result<Void> readAll(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));
        msgNotifyService.readAll(uid);
        return Result.success();
    }

    @ApiOperation("我的打赏消息列表")
    @PostMapping("/nearbyTalkRewardList")
    public Result<NearbyTalkRewardReply> nearbyTalkRewardList(@RequestHeader Map<String, String> headers) {
        log.info("MsgNotifyApi.nearbyTalkRewardList 消息列表");
        Long uid = userService.getUidByToken(getToken(headers));

        NearbyTalkRewardReply reply = new NearbyTalkRewardReply();
        Integer unReadNumber =0;
        QueryWrapper<NearbyTalkReward> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid",uid);
        queryWrapper.orderByDesc("create_time");
        List<NearbyTalkReward> nearbyTalkRewards = nearbyTalkRewardService.list(queryWrapper);
        for (NearbyTalkReward nearbyTalkReward : nearbyTalkRewards) {
            Integer status = nearbyTalkReward.getStatus();
            if (status == 0) {
                unReadNumber++;
            }
        }
        reply.setUnReadNumber(unReadNumber);
        reply.setNearbyTalkRewardList(nearbyTalkRewards);
        return Result.success(reply);
    }


    @ApiOperation("群消息列表")
    @PostMapping("/groupMessageList")
    public Result<List<GroupMessageListReply>> groupMessageList(@RequestHeader Map<String, String> headers,
                                                                @RequestBody NearbyTalkMsgRewardPageParam param) {
        log.info("NearbyTalkApi.groupMessageList param：{}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Integer page = param.getPage();
        Integer size = param.getSize();

        QueryWrapper<ChatGroupMsgNotice> groupWrapper = new QueryWrapper<>();
        groupWrapper.eq("uid", uid);
        groupWrapper.orderByDesc("create_time");
        Page<ChatGroupMsgNotice> msgNoticePage = chatGroupMsgNoticeMapper.selectPage(new Page<>(page, size), groupWrapper);

        List<ChatGroupMsgNotice> records = msgNoticePage.getRecords();
        List<GroupMessageListReply> replyList =Lists.newArrayList();

        for (ChatGroupMsgNotice record : records) {
            GroupMessageListReply reply = new GroupMessageListReply();
            BeanUtil.copyProperties(record, reply);

            Long groupId = record.getGroupId();
            ChatGroup byId = chatGroupService.getById(groupId);
            if (Objects.nonNull(byId)) {
                reply.setGroupName(byId.getGroupName());
                reply.setIcon(byId.getIcon());
            }
            replyList.add(reply);
        }
        return Result.success(replyList);
    }
}
