package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.UserInfoReply;
import com.ruoyi.mixun.dto.business.UserLookRecordReplay;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.UserWalletBalanceMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.UserLookRequest;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Api(tags = "用户查看(解锁用户)")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.UserLookApi")
@RequestMapping("/mixun/api/userLook")
public class UserLookApi extends BaseApi {


    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
//    用户钱包表
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IUserLookRecordService userLookRecordService;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private IQaPaperService paperService;
    @Autowired
    private IQaQuestionService qaQuestionService;
    @Autowired
    private IUserSpouseConfigService userSpouseConfigService;
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    @Autowired
    private ISingleBottleUserService singleBottleUserService;



    @ApiOperation("20积分解锁用户")
    @PostMapping("/lookUser_1")
    public Result<UserInfoReply> lookUser_1(@RequestHeader Map<String, String> headers,
                                            @Valid @RequestBody UserLookRequest userLookRequest) throws Exception {
        log.info("20积分解锁用户，userLookRequest={}",  userLookRequest);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long targetUid = userLookRequest.getTargetUid();
        Integer consumePints = 20;//消耗20积分

//        UserLookRecord userLookRecord = new UserLookRecord();
//        userLookRecord.setUid(uidBy);
//        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
//        if(CollUtil.isNotEmpty(userLookRecords) && userLookRecords.size() > 0){
//            Userinfo userinfoBy = userinfoService.selectByUid(uidBy);
//            if (userinfoBy.getUserStatus().equals(0)) {
//                return Result.failure("您需要发布信息，才可以继续查看");
//            }
//        }

        SingleBottleUser singleBottleUser = singleBottleUserService.selectByUid(targetUid);

        if (Objects.isNull(singleBottleUser)) {
            return Result.failure("查看的用户没有资料");
        }
        if (singleBottleUser.getUserStatus() == 0) {
            return Result.failure("查看的用户没有资料隐藏的");
        }
        //该用户被多少人查看了
        LambdaQueryWrapper<UserLookRecord> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(UserLookRecord::getTargetUid, targetUid);
        queryWrapper.ge(UserLookRecord::getLookTime, LocalDateTime.now());
        List<UserLookRecord> list = userLookRecordService.list(queryWrapper);
        if (list.size() >= 300) {
            return Result.failure("该用户今日被解锁次数过多，请明日再来解锁");
        }

        userLookRecordService.unlockUser(uidBy, targetUid, consumePints);
        UserSpouseConfig userSpouseConfig = userSpouseConfigService.getByUid(targetUid);

        if (!singleBottleUser.getIcon().startsWith("http"))
            singleBottleUser.setIcon(ossProperties.getImgDomain() + singleBottleUser.getIcon());

        UserInfoReply userInfoReply = new UserInfoReply();
        Userinfo userinfo = new Userinfo();
        BeanUtil.copyProperties(singleBottleUser, userinfo);
        userInfoReply.setUserinfo(userinfo);
        userInfoReply.setUserSpouseConfig(userSpouseConfig);
        return Result.success(userInfoReply);

    }


    @ApiOperation("50积分解锁用户")
    @PostMapping("/lookUser_2")
    public Result<UserInfoReply> lookUser_2(@RequestHeader Map<String, String> headers,
                                            @Valid @RequestBody UserLookRequest userLookRequest) throws Exception {
        log.info("50积分解锁用户，userLookRequest={}",  userLookRequest);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long targetUid = userLookRequest.getTargetUid();
        Integer consumePints = 50;//消耗50积分
//        UserLookRecord userLookRecord = new UserLookRecord();
//        userLookRecord.setUid(uidBy);
//        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
//        if(CollUtil.isNotEmpty(userLookRecords) && userLookRecords.size() > 0){
//            Userinfo userinfoBy = userinfoService.selectByUid(uidBy);
//            if (userinfoBy.getUserStatus().equals(0)) {
//                return Result.failure("您需要发布信息，才可以继续查看");
//            }
//        }
        Userinfo userinfo = userinfoService.selectByUid(targetUid);
        if (Objects.isNull(userinfo)) {
            return Result.failure("查看的用户没有资料");
        }
//        用户状态（1是开放，默认0是关闭）
        if (userinfo.getUserStatus() == 0) {
            return Result.failure("查看的用户没有资料，隐藏了");
        }
        //该用户被多少人查看了
        LambdaQueryWrapper<UserLookRecord> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(UserLookRecord::getTargetUid, targetUid);
        queryWrapper.ge(UserLookRecord::getLookTime, LocalDateTime.now());
        List<UserLookRecord> list = userLookRecordService.list(queryWrapper);
        if (list.size() >= 300) {
            return Result.failure("该用户今日被解锁次数过多，请明日再来解锁");
        }
        userLookRecordService.unlockUser(uidBy, targetUid, consumePints);
        //择偶配置表
        UserSpouseConfig userSpouseConfig = userSpouseConfigService.getByUid(targetUid);

        if (!userinfo.getIcon().startsWith("http"))
            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//        设置用户信息和配偶配置信息
        UserInfoReply userInfoReply = new UserInfoReply();
        userInfoReply.setUserinfo(userinfo);
        userInfoReply.setUserSpouseConfig(userSpouseConfig);
        return Result.success(userInfoReply);
    }


    @ApiOperation("按题目数量算积分解锁用户（跳过问题回答）")
    @PostMapping("/lookUser_3")
    public Result<UserInfoReply> lookUser_3(@RequestHeader Map<String, String> headers,
                                            @Valid @RequestBody UserLookRequest userLookRequest) throws Exception {
        log.info("按题目数量算积分解锁用户，userLookRequest={}",  userLookRequest);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long targetUid = userLookRequest.getTargetUid();

        Userinfo userinfoBy = userinfoService.selectByUid(uidBy);
//        UserLookRecord userLookRecord = new UserLookRecord();
//        userLookRecord.setUid(uidBy);
//        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
//        if(CollUtil.isNotEmpty(userLookRecords) && userLookRecords.size() > 0){
//            if (userinfoBy.getUserStatus().equals(0)) {
//                return Result.failure("您需要发布信息，才可以继续查看");
//            }
//        }
        Userinfo userinfo = userinfoService.selectByUid(targetUid);
        if (Objects.isNull(userinfo)) {
            return Result.failure("查看的用户没有资料");
        }
        if (userinfo.getUserStatus() == 0) {
            return Result.failure("查看的用户没有资料隐藏的");
        }
        //该用户被多少人查看了
        LambdaQueryWrapper<UserLookRecord> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(UserLookRecord::getTargetUid, targetUid);
        queryWrapper.ge(UserLookRecord::getLookTime, LocalDateTime.now());
        List<UserLookRecord> list = userLookRecordService.list(queryWrapper);
        if (list.size() >= 300) {
            return Result.failure("该用户今日被解锁次数过多，请明日再来解锁");
        }
        //等级不能跳过高等级的
        Integer privilegeLevelBy = userinfoService.getPrivilegeLevel(userinfoBy.getMemberLevel());
        Integer privilegeLevel = userinfoService.getPrivilegeLevel(userinfo.getMemberLevel());
        if (privilegeLevelBy < privilegeLevel) {
            return Result.failure("对方等级比你高，您不能跳过对方问答");
        }
        Integer questionNum = 1;
        //对方的问题数量
        QaPaper qaPaper = new QaPaper();
        qaPaper.setUid(targetUid);
        qaPaper.setStatus(2);
        QaPaper one = paperService.getOne(qaPaper);
        if (Objects.nonNull(one)) {
            Long id = one.getId();
            QaQuestion qaQuestion = new QaQuestion();
            qaQuestion.setUid(targetUid);
            qaQuestion.setPaperId(id);
            List<QaQuestion> list1 = qaQuestionService.getList(qaQuestion);
            if (CollUtil.isNotEmpty(list1)) {
                questionNum = list1.size();
            }
        }

        Integer consumePints = questionNum * 500;//每题消耗50积分
        userLookRecordService.unlockUser(uidBy, targetUid, consumePints);

        UserSpouseConfig userSpouseConfig = userSpouseConfigService.getByUid(targetUid);

        if (!userinfo.getIcon().startsWith("http"))
            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());

        UserInfoReply userInfoReply = new UserInfoReply();
        userInfoReply.setUserinfo(userinfo);
        userInfoReply.setUserSpouseConfig(userSpouseConfig);
        return Result.success(userInfoReply);
    }


    @ApiOperation("解锁记录")
    @PostMapping("/lookRecord")
    public Result<List<UserLookRecordReplay>> lookRecord(@RequestHeader Map<String, String> headers) {

        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isEmpty(userLookRecords)) {
            return Result.success(null);
        }
        List<Long> uidList = userLookRecords.stream().map(UserLookRecord::getTargetUid).collect(Collectors.toList());
        Map<Long, Userinfo> map = null;
        if (CollUtil.isNotEmpty(uidList)) {
            map = userinfoService.selectListByUidList(uidList).stream().collect(Collectors.toMap(Userinfo::getUid, i -> i));
        }
        List<UserLookRecordReplay> list = Lists.newArrayList();
        for (UserLookRecord lookRecord : userLookRecords) {
            UserLookRecordReplay userLookRecordReplay = new UserLookRecordReplay();
            BeanUtil.copyProperties(lookRecord, userLookRecordReplay);
            if (Objects.nonNull(map)) {
                Userinfo userinfo = map.get(lookRecord.getTargetUid());
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    userLookRecordReplay.setUserinfo(userinfo);
                }
            }
            list.add(userLookRecordReplay);
        }

        eventTrackLogService.insert(uidBy, "user_look_record", EventTypeEnum.bechecked, commonParam);
        return Result.success(list);
    }

    @ApiOperation("我被解锁次数")
    @PostMapping("/unlockMeCount")
    public Result<Integer> unlockMeCount(@RequestHeader Map<String, String> headers) {

        Long uidBy = userService.getUidByToken(getToken(headers));
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setTargetUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        return Result.success(userLookRecords.size());
    }


    @ApiOperation("我被解锁记录")
    @PostMapping("/unlockMeRecord")
    public Result<List<UserLookRecordReplay>> unlockMeRecord(@RequestHeader Map<String, String> headers) {

        CommonParam commonParam = getCommonParam(headers);

        Long uidBy = userService.getUidByToken(getToken(headers));
        UserLookRecord userLookRecord = new UserLookRecord();
        userLookRecord.setTargetUid(uidBy);
        List<UserLookRecord> userLookRecords = userLookRecordService.selectUserLookRecordList(userLookRecord);
        if (CollUtil.isEmpty(userLookRecords)) {
            return Result.success(null);
        }
        Integer consumePints = 10;
        UserWalletBalance userWallet = userWalletBalanceService.getUserWallet(uidBy, true);
        Integer freePointsBalance = userWallet.getFreePoints();
        Integer rechargePointsBalance = userWallet.getRechargePoints();
        Integer revenuePointsBalance = userWallet.getRevenuePoints();
        if (freePointsBalance + rechargePointsBalance + revenuePointsBalance < consumePints) {
            throw new CustomException("积分余额不足，请先去充值！");
        }
        Integer freePointsConsume = userWallet.getFreePoints();
        Integer rechargePointsConsume = userWallet.getRechargePoints();
        Integer revenuePointsConsume = userWallet.getRevenuePoints();
        //汇合支付，先扣免费 再扣充值 再提现
        if (freePointsBalance >= consumePints) {
            freePointsConsume = consumePints;
            rechargePointsConsume = 0;
            revenuePointsConsume = 0;
        } else if (freePointsBalance + rechargePointsBalance >= consumePints) {
            freePointsConsume = freePointsBalance;
            rechargePointsConsume = consumePints - freePointsBalance;
            revenuePointsConsume = 0;
        } else {
            freePointsConsume = freePointsBalance;
            rechargePointsConsume = rechargePointsConsume;
            revenuePointsConsume = consumePints - freePointsBalance - rechargePointsBalance;
        }
        if (!userWalletBalanceService.doRecharge(uidBy, uidBy, FundSource.LOOK_ME_RECORD, -rechargePointsConsume, -freePointsConsume, -revenuePointsConsume)) {
            log.error("更新钱包失败,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                    uidBy, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
            throw new RuntimeException("查看我被解锁记录，消费更新钱包失败!");
        }
        List<Long> uidList = userLookRecords.stream().map(UserLookRecord::getUid).collect(Collectors.toList());
        Map<Long, Userinfo> map = null;
        if (CollUtil.isNotEmpty(uidList)) {
            map = userinfoService.selectListByUidList(uidList).stream().collect(Collectors.toMap(Userinfo::getUid, i -> i));
        }
        List<UserLookRecordReplay> list = Lists.newArrayList();
        for (UserLookRecord lookRecord : userLookRecords) {
            UserLookRecordReplay userLookRecordReplay = new UserLookRecordReplay();
            BeanUtil.copyProperties(lookRecord, userLookRecordReplay);
            if (Objects.nonNull(map)) {
                Userinfo userinfo = map.get(lookRecord.getUid());
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    userLookRecordReplay.setUserinfo(userinfo);
                }
            }
            list.add(userLookRecordReplay);
        }

        eventTrackLogService.insert(uidBy, "un_lock_me_record", EventTypeEnum.pre_pay_bechecked, commonParam);
        return Result.success(list);
    }

}
