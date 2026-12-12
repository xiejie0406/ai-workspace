package com.ruoyi.mixun.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.UserComplainInfo;
import com.ruoyi.mixun.dto.business.UserComplainDTO;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.UserComplainCircleParam;
import com.ruoyi.mixun.vo.business.UserComplainGroupParam;
import com.ruoyi.mixun.vo.business.UserComplainParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Api(tags = "举报相关接口")
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.UserComplainApi")
@RequestMapping("/mixun/api/complain")
public class UserComplainApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private UserComplainService userComplainService;
    @Autowired
    private IMsgNotifyService msgNotifyService;
    @Autowired
    private IChatGroupUserService chatGroupUserService;
    @Autowired
    private IUserLookRecordService userLookRecordService;



    @ApiOperation("举报用户")
    @PostMapping("/complain")
    public Result<Void> complain(@RequestHeader Map<String, String> headers,
                                 @RequestBody UserComplainParam userComplainParam) {
        log.info("UserComplainApi.complain userComplainParam={}", userComplainParam);
        Long uid = userService.getUidByToken(getToken(headers));

        Validate.notNull(userComplainParam.getReportedUid(), "被举报的uid为空");
//        Validate.notEmpty(userComplainParam.getReasonIds(), "举报原因为空");
//        Validate.notEmpty(complainParam.getImages(), "上传截图为空");

        //举报前，必须查看了这个人 (查看记录表)
//        UserLookRecord userLookRecord = new UserLookRecord();
//        userLookRecord.setUid(uid);
//        userLookRecord.setTargetUid(userComplainParam.getReportedUid());
//        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
//        if (CollUtil.isEmpty(userLookRecords)) {
//            return Result.failure("无权限举报！");
//        }

        UserComplainDTO userComplainDTO = new UserComplainDTO();
        userComplainDTO.setUid(uid);
        userComplainDTO.setReportedUid(userComplainParam.getReportedUid());
        userComplainDTO.setReason(userComplainParam.getReasonIds().toString());
//        userComplainDTO.setImageUrls(userComplainParam.getImages());
        userComplainDTO.setDetail(userComplainParam.getDetail() == null ? "" : userComplainParam.getDetail());
        boolean result = userComplainService.complain(userComplainDTO);

        return result ? Result.success() : Result.failure("举报失败");
    }


    @ApiOperation("举报群聊")
    @PostMapping("/complainGroup")
    public Result<Void> complainGroup(@RequestHeader Map<String, String> headers,
                                 @RequestBody UserComplainGroupParam param) {
        log.info("UserComplainApi.complainGroup complainGroup={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Validate.notNull(param.getGroupId(), "被举报的群聊id为空");

        UserComplainInfo userComplainInfo = new UserComplainInfo();
        BeanUtils.copyProperties(param,userComplainInfo);
        userComplainInfo.setRelatedId(param.getGroupId());
        userComplainInfo.setReason(param.getReason().toString());
        userComplainInfo.setComplainType(1);
        userComplainInfo.setUid(uid);
        userComplainInfo.setCreateTime(new Date());

        boolean b = userComplainService.save(userComplainInfo);
        if (b) {
            //消息通知
            MsgNotify msgNotify = new MsgNotify();
            msgNotify.setUid(uid);
            msgNotify.setTitle("举报群聊提交成功");
            msgNotify.setNotifyType(2);
            msgNotify.setMsgType(2);
            msgNotify.setContent("感谢您对密询社区环境的关注与支持，您的举报已收悉。我们重视每一位用户的隐私保护您的举报信息将严格保密，不会被泄露给被举报方或其他第三方。");
            msgNotify.setCreateTime(new Date());
            msgNotifyService.insertMsgNotify(msgNotify);
            return Result.success();
        }else {
            return Result.failure("举报失败");
        }
    }

    @ApiOperation("举报圈子")
    @PostMapping("/complainCircle")
    public Result<Void> complainCircle(@RequestHeader Map<String, String> headers,
                                       @RequestBody UserComplainGroupParam param) {
        log.info("UserComplainApi.complainCircle param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long groupId = param.getGroupId();

        Validate.notNull(groupId, "被举报的圈子id为空");

        UserComplainInfo userComplainInfo = new UserComplainInfo();
        BeanUtils.copyProperties(param,userComplainInfo);
        userComplainInfo.setReason(param.getReason().toString());
        userComplainInfo.setCircleId(groupId);
        userComplainInfo.setRelatedId(groupId);
        userComplainInfo.setGroupId(null);
        userComplainInfo.setComplainType(2);
        userComplainInfo.setUid(uid);
        userComplainInfo.setCreateTime(new Date());
        boolean b = userComplainService.save(userComplainInfo);
        if (b) {
            //消息通知
            MsgNotify msgNotify = new MsgNotify();
            msgNotify.setUid(uid);
            msgNotify.setTitle("举报圈子提交成功");
            msgNotify.setNotifyType(2);
            msgNotify.setMsgType(2);
            msgNotify.setContent("感谢您对密询社区环境的关注与支持，您的举报已收悉。我们重视每一位用户的隐私保护您的举报信息将严格保密，不会被泄露给被举报方或其他第三方。");
            msgNotify.setCreateTime(new Date());
            msgNotifyService.insertMsgNotify(msgNotify);
            return Result.success();
        }else {
            return Result.failure("举报失败");
        }
    }

    @ApiOperation("举报说说")
    @PostMapping("/complainwNearbyTalk")
    public Result<Void> complainwNearbyTalk(@RequestHeader Map<String, String> headers,
                                            @RequestBody UserComplainCircleParam param) {
        log.info("UserComplainApi.complainwNearbyTalk param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Validate.notNull(param.getId(), "被举报的说说id为空");

        UserComplainInfo userComplainInfo = new UserComplainInfo();
        BeanUtils.copyProperties(param,userComplainInfo);
        userComplainInfo.setReason(param.getReason().toString());
        userComplainInfo.setTalkId(param.getId());

        userComplainInfo.setRelatedId(param.getId());
        userComplainInfo.setComplainType(3);
        userComplainInfo.setUid(uid);
        userComplainInfo.setCreateTime(new Date());
        boolean b = userComplainService.save(userComplainInfo);
        if (b) {
            //消息通知
            MsgNotify msgNotify = new MsgNotify();
            msgNotify.setUid(uid);
            msgNotify.setTitle("举报说说提交成功");
            msgNotify.setNotifyType(2);
            msgNotify.setMsgType(2);
            msgNotify.setContent("感谢您对密询社区环境的关注与支持，您的举报已收悉。我们重视每一位用户的隐私保护您的举报信息将严格保密，不会被泄露给被举报方或其他第三方。");
            msgNotify.setCreateTime(new Date());
            msgNotifyService.insertMsgNotify(msgNotify);
            return Result.success();
        }else {
            return Result.failure("举报失败");
        }

    }


    @ApiOperation("个人主页举报")
    @PostMapping("/personalHomepageReport")
    public Result<Void> personalHomepageReport(@RequestHeader Map<String, String> headers,
                                            @RequestBody UserComplainCircleParam param) {
        log.info("UserComplainApi.personalHomepageReport param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Validate.notNull(param.getId(), "被举报的id为空");
        UserComplainInfo userComplainInfo = new UserComplainInfo();
        BeanUtils.copyProperties(param,userComplainInfo);
        userComplainInfo.setReason(param.getReason().toString());
        userComplainInfo.setComplainType(0);
        userComplainInfo.setUid(uid);
        userComplainInfo.setReportedUid(param.getId());
        userComplainInfo.setCreateTime(new Date());
        boolean b = userComplainService.save(userComplainInfo);
        if (b) {
            //消息通知
            MsgNotify msgNotify = new MsgNotify();
            msgNotify.setUid(uid);
            msgNotify.setTitle("举报用户提交成功");
            msgNotify.setNotifyType(2);
            msgNotify.setMsgType(2);
            msgNotify.setContent("感谢您对密询社区环境的关注与支持，您的举报已收悉。我们重视每一位用户的隐私保护您的举报信息将严格保密，不会被泄露给被举报方或其他第三方。");
            msgNotify.setCreateTime(new Date());
            msgNotifyService.insertMsgNotify(msgNotify);
            return Result.success();
        }else {
            return Result.failure("举报失败");
        }

    }


    @ApiOperation("我的举报记录")
    @PostMapping("/complainRecord")
    public Result<List<UserComplainInfo>> complainRecord(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));

        LambdaQueryWrapper<UserComplainInfo> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(UserComplainInfo::getUid, uid);
        List<UserComplainInfo> list = userComplainService.list(queryWrapper);
        return Result.success(list);

    }


}
