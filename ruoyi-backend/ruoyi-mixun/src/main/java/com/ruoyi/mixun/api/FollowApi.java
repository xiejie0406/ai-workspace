package com.ruoyi.mixun.api;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.MyHomePageDto;
import com.ruoyi.mixun.dto.business.FollowAttentionActivityDto;
import com.ruoyi.mixun.dto.business.FollowListReply;
import com.ruoyi.mixun.dto.business.UserNewFocusDetailReply;
import com.ruoyi.mixun.dto.business.UserNewFocusReply;
import com.ruoyi.mixun.mapper.FollowCancelMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService;
import com.ruoyi.mixun.vo.business.FollowIdParam;
import com.ruoyi.mixun.vo.business.FollowParam;
import com.ruoyi.mixun.vo.business.IsFollowParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.redisson.api.RSet;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.ruoyi.mixun.common.constant.RedisKeys.FAN_PREFIX;
import static com.ruoyi.mixun.common.constant.RedisKeys.FOLLOW_PREFIX;

/**
 * <p>
 * 粉丝控制器
 * </p>
 */
@Slf4j
@Api(tags = "粉丝关注接口")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.FollowApi")
@RequestMapping("/mixun/api/follow")
public class FollowApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IFollowService followService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private INearbyTalkService nearbyTalkService;
    @Autowired
    private IUserPrivacySettingsService userPrivacySettingsService;
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    @Autowired
    private IUserContactBookService userContactBookService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private UserWalletLogDao walletLogDao;
    @Autowired
    private FollowCancelMapper followCancelMapper;
    @Autowired
    private UserAuthInfoService userAuthInfoService;
    @Autowired
    private UserCancelRecordService userCancelRecordService;
    @Autowired
    private ChannelKafkaSendFacadeService channelKafkaSendFacadeService;

//    @ApiOperation("关注或者取关")
//    @PostMapping("/clickFollow")
//    public Result<Void> clickFollow(@RequestHeader Map<String, String> headers,
//                                    @RequestBody @Valid IsFollowParam param) {
//        log.info("FollowApi.clickFollow param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        Boolean isFollow = param.getIsFollow();
//        Long followUserId = param.getFollowUserId();
//
//        String key = FOLLOW_PREFIX + uidBy;
//        // 判断到底是关注还是取关
//        if (isFollow) {
//            // 2.关注，新增数据
//            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uidBy).eq("follow_user_id", followUserId);
//            Follow follow = followService.getOne(followWrapper);
//            if (Objects.isNull(follow)) {
//                Follow followDb = new Follow();
//                followDb.setUserId(uidBy);
//                followDb.setFollowUserId(followUserId);
//                boolean isSuccess = followService.save(followDb);
//                if (isSuccess) {
//                    // 把关注用户的id，放入redis的set集合 sadd userId followerUserId
//                    RSet<String> followerSet = redissonClient.getSet(key);
//                    followerSet.add(followUserId.toString());
//                }
//            } else {
//                follow.setCreateTime(LocalDateTime.now());
//                followService.updateById(follow);
//            }
//        } else {
//            // 3.取关，删除 delete from tb_follow where user_id = ? and follow_user_id = ?
//            boolean isSuccess = followService.remove(new QueryWrapper<Follow>()
//                    .eq("user_id", uidBy).eq("follow_user_id", followUserId));
//            if (isSuccess) {
//                // 把关注用户的id从Redis集合中移除
//                // 获取 Redis 中的 set 集合
//                RSet<String> followerSet = redissonClient.getSet(key);
//                // 将关注用户的 ID 从 set 集合中移除
//                followerSet.remove(followUserId.toString());
//            }
//        }
//        return Result.success();
//    }


    @ApiOperation("关注或者取关-前三个关注名额")
    @PostMapping("/clickFollow")
    public Result<FollowAttentionActivityDto> clickFollow(@RequestHeader Map<String, String> headers,
                                                            @RequestBody @Valid IsFollowParam param) throws InterruptedException {
        log.info("FollowApi.clickFollow param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Boolean isFollow = param.getIsFollow();
        Long followUserId = param.getFollowUserId();
        if (Objects.nonNull(followUserId) && followUserId.equals(uidBy)){
            return Result.failure("您不能关注自己");
        }
        FollowAttentionActivityDto dto = new FollowAttentionActivityDto();

        String key = FOLLOW_PREFIX + uidBy;
        String fanKey = FAN_PREFIX + followUserId;
        // 判断到底是关注还是取关
        if (isFollow) {
            // 2.关注，新增数据
            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uidBy).eq("follow_user_id", followUserId);
            Follow follow = followService.getOne(followWrapper);

            if (Objects.isNull(follow)) {
                User user = userService.selectUserByUserid(uidBy);
                QueryWrapper<UserCancelRecord> recordQueryWrapper = new QueryWrapper<UserCancelRecord>().eq("phone", user.getPhone());
                long counted = userCancelRecordService.count(recordQueryWrapper);

                QueryWrapper<Follow> followCountWrapper = new QueryWrapper<Follow>().eq("user_id", uidBy);
                long count = followService.count(followCountWrapper);

                QueryWrapper<FollowCancel> followCancelQueryWrapper = new QueryWrapper<FollowCancel>().eq("user_id", uidBy).eq("cancel_user_id", followUserId);
                Long l = followCancelMapper.selectCount(followCancelQueryWrapper);
                if (count < 3 && counted == 0 && l<1) {

                    User user1 = userService.getById(uidBy);
                    Integer rewardCount = user1.getRewardCount();

                    UserAuthInfo userAuthInfo = userAuthInfoService.getUserAuthInfo(uidBy);
                    UserAuthInfo userAuthInfo1 = userAuthInfoService.getUserAuthInfo(followUserId);
                    if (Objects.nonNull(userAuthInfo) && Objects.nonNull(userAuthInfo1) && rewardCount > 0) {

                        user1.setRewardCount(rewardCount - 1);
                        userService.updateById(user1);

                        User user2 = userService.getById(followUserId);
                        Integer focusRewards = user2.getFocusRewards();
                        if (Objects.nonNull(focusRewards)){
                            user2.setFocusRewards(focusRewards+2);
                        }else {
                            user2.setFocusRewards(2);
                        }
                        userService.updateById(user2);

                        //防止并发登录
                        RLock lock = redissonClient.getLock("userwalletfollow:lock:" + uidBy);
                        try {
                            if (!lock.tryLock(3L, 5L, TimeUnit.SECONDS)) {
                                log.warn("用户消费异常:重复升级群 -> uidBy:{}", uidBy);
                                throw new RuntimeException("请勿重复升级群");
                            }
                            QueryWrapper<UserWalletBalance> balanceQueryWrapper = new QueryWrapper<UserWalletBalance>().eq("uid", followUserId);
                            UserWalletBalance userWallet = userWalletBalanceService.getOne(balanceQueryWrapper);
                            int money = 2;
                            BigDecimal value = BigDecimal.valueOf(money);
                            userWallet.setSecretMoney(userWallet.getSecretMoney().add(value));
                            userWalletBalanceService.updateById(userWallet);


                            UserWalletLog userWalletLog = new UserWalletLog();
                            userWalletLog.setUid(followUserId);
                            userWalletLog.setLogType(2);
                            userWalletLog.setDetailType(3);
                            userWalletLog.setDetailDesc("前三关注收益");

                            userWalletLog.setSecretMoney(value);
                            userWalletLog.setBeforeCoinAmount(userWallet.getRechargePoints());
                            userWalletLog.setCoinAmount(0);
                            userWalletLog.setAfterCoinAmount(userWallet.getRechargePoints());

                            userWalletLog.setBeforeFreeCoinAmount(userWallet.getFreePoints());
                            userWalletLog.setFreeCoinAmount(0);
                            userWalletLog.setAfterFreeCoinAmount(userWallet.getFreePoints());

                            userWalletLog.setBeforeRevenueCoinAmount(userWallet.getRevenuePoints());
                            userWalletLog.setRevenueCoinAmount(0);
                            userWalletLog.setAfterRevenueCoinAmount(userWallet.getRevenuePoints());

                            userWalletLog.setCreateAt(LocalDateTime.now());
                            walletLogDao.save(userWalletLog);

                            if (Objects.nonNull(commonParam) && commonParam.getPlatType() == 4) {
                                channelKafkaSendFacadeService.sendKafkaChannelFollow(uidBy, commonParam);
                            }
                        } catch (Exception e) {
                            log.error("消耗200积分出现异常", e);
                            e.printStackTrace();
                            throw e;
                        } finally {
                            if (lock.isLocked()) {
                                lock.unlock();
                            }
                        }
                    }
                    dto.setFirstThreeConcerns(true);
                }else {
                    dto.setFirstThreeConcerns(false);
                }

                Follow followDb = new Follow();
                followDb.setUserId(uidBy);
                followDb.setFollowUserId(followUserId);
                boolean isSuccess = followService.save(followDb);
                if (isSuccess) {
                    // 把关注用户的id，放入redis的set集合 sadd userId followerUserId
                    RSet<String> followerSet = redissonClient.getSet(key);
                    followerSet.add(followUserId.toString());

                    RSet<String> fanSet = redissonClient.getSet(fanKey);
                    fanSet.add(uidBy.toString());
                }
            } else {
                follow.setCreateTime(LocalDateTime.now());
                followService.updateById(follow);
            }
        } else {
            // 3.取关，删除 delete from tb_follow where user_id = ? and follow_user_id = ?
            boolean isSuccess = followService.remove(new QueryWrapper<Follow>()
                    .eq("user_id", uidBy).eq("follow_user_id", followUserId));
            if (isSuccess) {
                // 把关注用户的id从Redis集合中移除
                // 获取 Redis 中的 set 集合
                RSet<String> followerSet = redissonClient.getSet(key);
                // 将关注用户的 ID 从 set 集合中移除
                followerSet.remove(followUserId.toString());

                RSet<String> fanSet = redissonClient.getSet(fanKey);
                fanSet.remove(uidBy.toString());



                // 取消关注表
                QueryWrapper<FollowCancel> cancelQueryWrapper = new QueryWrapper<>();
                cancelQueryWrapper.eq("user_id",uidBy);
                cancelQueryWrapper.eq("cancel_user_id",followUserId);
                FollowCancel followCancel = followCancelMapper.selectOne(cancelQueryWrapper);
                if (Objects.isNull(followCancel)){
                    FollowCancel cancel = new FollowCancel();
                    cancel.setUserId(uidBy);
                    cancel.setCancelUserId(followUserId);
                    followCancelMapper.insert(cancel);
                } else {
                    followCancel.setCreateTime(new Date());
                    followCancelMapper.updateById(followCancel);
                }
            }
        }
        return Result.success(dto);
    }



    @ApiOperation("是否关注")
    @PostMapping("/isFollow")
    public Result<String> isFollow(@RequestHeader Map<String, String> headers,
                                   @RequestBody @Valid IsFollowParam param) {
        log.info("FollowApi.isFollow param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        Long followUserId = param.getFollowUserId();
        // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
        Long count = followService.query().eq("user_id", uidBy).eq("follow_user_id", followUserId).count();
        // 3.判断
        if (count > 0) {
            return Result.success("true");
        } else {
            return Result.success("false");
        }
    }

    @ApiOperation("关注列表")
    @PostMapping("/attentionList")
    public Result<List<FollowListReply>> attentionList(@RequestHeader Map<String, String> headers, @RequestBody @Nullable FollowParam param) {
        log.info("FollowApi.attentionList param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long uid = param.getUid();
        String name = param.getName();
        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
        if (Objects.nonNull(uid)){
            followQueryWrapper.eq("user_id", uid);
        }else {
            followQueryWrapper.eq("user_id", uidBy);
        }
//        List<Follow> followList = followService.list(followQueryWrapper);
        List<Follow> followList = followService.page(new Page<>(param.getPage(), param.getSize()), followQueryWrapper).getRecords();
        List<FollowListReply> list = Lists.newArrayList();
        for (Follow follow : followList) {
            //2、 在消息基础上，加上用户信息
            FollowListReply followListReply = new FollowListReply();
            Long FollowUserId = follow.getFollowUserId();
            QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", FollowUserId);
            Userinfo userinfo = userinfoService.getOne(wrapper);
            if (Objects.nonNull(userinfo)) {
//                3、给一个默认的头像
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            followListReply.setUserinfo(userinfo);

            String key = FOLLOW_PREFIX + FollowUserId;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            followListReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", FollowUserId);
            long count = nearbyTalkService.count(talkQueryWrapper);
            followListReply.setWorks((int) count);

            list.add(followListReply);
        }
        if (StringUtils.isNotBlank(name)) {
            list = list.stream().filter(item -> item.getUserinfo().getNickname().contains(name)).collect(Collectors.toList());
        }
        return Result.success(list);
    }


    @ApiOperation("粉丝列表")
    @PostMapping("/fanList")
    public Result<List<FollowListReply>> fanList(@RequestHeader Map<String, String> headers, @RequestBody @Nullable FollowParam param) {
        log.info("FollowApi.fanList param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));


        Long uid = param.getUid();
        String name = param.getName();
        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
        if (Objects.nonNull(uid)){
            followQueryWrapper.eq("follow_user_id", uid);
        }else {
            followQueryWrapper.eq("follow_user_id", uidBy);
        }
//        followQueryWrapper.eq("follow_user_id", uidBy);
        List<Follow> followList = followService.page(new Page<>(param.getPage(), param.getSize()), followQueryWrapper).getRecords();

        List<FollowListReply> list = Lists.newArrayList();
        for (Follow follow : followList) {
            //2、 在消息基础上，加上用户信息
            FollowListReply followListReply = new FollowListReply();
            Long userId = follow.getUserId();

            QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", userId);
            Userinfo userinfo = userinfoService.getOne(wrapper);
            if (Objects.nonNull(userinfo)) {
//                3、给一个默认的头像
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            followListReply.setUserinfo(userinfo);


            String key = FOLLOW_PREFIX + userId;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            followListReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", userId);
            long count = nearbyTalkService.count(talkQueryWrapper);
            followListReply.setWorks((int) count);

            QueryWrapper<Follow> followWrapper = new QueryWrapper<>();
            followWrapper.eq("user_id", uidBy);
            followWrapper.eq("follow_user_id", follow.getFollowUserId());
            Follow one = followService.getOne(followWrapper);
            if (Objects.nonNull(one)) {
                followListReply.setCommonFollow(1);
            }else {
                followListReply.setCommonFollow(0);
            }
            list.add(followListReply);
        }

        if (StringUtils.isNotBlank(name)) {
            list = list.stream().filter(item -> item.getUserinfo().getNickname().contains(name)).collect(Collectors.toList());
        }
        return Result.success(list);
    }


    @ApiOperation("粉丝列表-他人主页")
    @PostMapping("/fanListOther")
    public Result<List<FollowListReply>> fanListOther(@RequestHeader Map<String, String> headers, @RequestBody @Nullable FollowParam param) {
        log.info("FollowApi.fanListOther param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));


        Long uid = param.getUid();
        String name = param.getName();
        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
        if (Objects.nonNull(uid)){
            followQueryWrapper.eq("follow_user_id", uid);
        }else {
            followQueryWrapper.eq("follow_user_id", uidBy);
        }
//        followQueryWrapper.eq("follow_user_id", uidBy);
        List<Follow> followList = followService.page(new Page<>(param.getPage(), param.getSize()), followQueryWrapper).getRecords();

        List<FollowListReply> list = Lists.newArrayList();
        for (Follow follow : followList) {
            //2、 在消息基础上，加上用户信息
            FollowListReply followListReply = new FollowListReply();
            Long userId = follow.getUserId();

            QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", userId);
            Userinfo userinfo = userinfoService.getOne(wrapper);
            if (Objects.nonNull(userinfo)) {
//                3、给一个默认的头像
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            followListReply.setUserinfo(userinfo);


            String key = FOLLOW_PREFIX + userId;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            followListReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", userId);
            long count = nearbyTalkService.count(talkQueryWrapper);
            followListReply.setWorks((int) count);


            QueryWrapper<Follow> followQueryWrapper1 = new QueryWrapper<>();
            followQueryWrapper1.eq("user_id", uidBy);
            followQueryWrapper1.eq("follow_user_id", userId);
            long count1 = followService.count(followQueryWrapper1);
            if (count1 > 0) {
                followListReply.setIsFollow(true);
            } else {
                followListReply.setIsFollow(false);
            }
            list.add(followListReply);
        }

        if (StringUtils.isNotBlank(name)) {
            list = list.stream().filter(item -> item.getUserinfo().getNickname().contains(name)).collect(Collectors.toList());
        }
        return Result.success(list);
    }

    @ApiOperation("关注列表-他人主页")
    @PostMapping("/attentionListOther")
    public Result<List<FollowListReply>> attentionListOther(@RequestHeader Map<String, String> headers, @RequestBody @Nullable FollowParam param) {
        log.info("FollowApi.attentionListOther param={}", param);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long uid = param.getUid();
        String name = param.getName();

        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
        if (Objects.nonNull(uid)){
            followQueryWrapper.eq("user_id", uid);
        }
        List<Follow> followList = followService.page(new Page<>(param.getPage(), param.getSize()), followQueryWrapper).getRecords();
        List<FollowListReply> list = Lists.newArrayList();
        for (Follow follow : followList) {
            //2、 在消息基础上，加上用户信息
            FollowListReply followListReply = new FollowListReply();
            Long FollowUserId = follow.getFollowUserId();
            QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", FollowUserId);
            Userinfo userinfo = userinfoService.getOne(wrapper);
            if (Objects.nonNull(userinfo)) {
//                3、给一个默认的头像
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            followListReply.setUserinfo(userinfo);

            String key = FOLLOW_PREFIX + FollowUserId;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            followListReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", FollowUserId);
            long count = nearbyTalkService.count(talkQueryWrapper);
            followListReply.setWorks((int) count);


            QueryWrapper<Follow> followQueryWrapper1 = new QueryWrapper<>();
            followQueryWrapper1.eq("user_id", uidBy);
            followQueryWrapper1.eq("follow_user_id", FollowUserId);
            long count1 = followService.count(followQueryWrapper1);
            if (count1 > 0) {
                followListReply.setIsFollow(true);
            }else {
                followListReply.setIsFollow(false);
            }
            list.add(followListReply);
        }
        if (StringUtils.isNotBlank(name)) {
            list = list.stream().filter(item -> item.getUserinfo().getNickname().contains(name)).collect(Collectors.toList());
        }
        return Result.success(list);
    }


//    @ApiOperation("检测30天不活跃")
//    @PostMapping("/UserInactive")
//    public Result<Void> UserInactive(@RequestHeader Map<String, String> headers) {
//        log.info("FollowApi.UserInactive执行了");
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
//        followQueryWrapper.eq("follow_user_id", uidBy);
//        followQueryWrapper.lt("create_time", LocalDateTime.MIN.minusDays(30));
//        followService.remove(followQueryWrapper);
////        TODO 清空redis
//        return Result.success();
//    }

    @ApiOperation("我的主页粉丝、关注信息")
    @PostMapping("/myHomePage")
    public Result<MyHomePageDto> myHomePage(@RequestHeader Map<String, String> headers) {
        log.info("FollowApi.myHomePage 执行了");
        Long uidBy = userService.getUidByToken(getToken(headers));
        User byId = userService.getById(uidBy);
        QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uidBy);
        Userinfo userinfo = userinfoService.getOne(userinfoQueryWrapper);

        MyHomePageDto myHomePageDto = new MyHomePageDto();
        QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uidBy).eq("related_uid", userinfo.getUid());
        UserContactBook book = userContactBookService.getOne(bookQueryWrapper);
        if (Objects.nonNull(book)) {
            if (!userinfo.getNickname().equals(book.getRemarkName())) {
                userinfo.setNickname(book.getRemarkName());
            }
        }
        myHomePageDto.setUserinfo(userinfo);
//        if (Objects.isNull(byId)) {
//            String mixun = IdGenerator.generate("mixun");
//            byId.setMixunId(mixun);
//            userService.updateById(byId);
//            userinfo.setMixunId(mixun);
//            userinfoService.updateById(userinfo);
//        }
        String mixunId = byId.getMixunId();
        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
        followQueryWrapper.eq("follow_user_id", uidBy);
        Long fanCount = followService.count(followQueryWrapper);

        QueryWrapper<Follow> QueryWrapper = new QueryWrapper<>();
        QueryWrapper.eq("user_id", uidBy);
        Long followCount = followService.count(QueryWrapper);

        Long likeCount = 0L;
        LambdaQueryWrapper<NearbyTalk> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(uidBy), NearbyTalk::getUid, uidBy);
        List<NearbyTalk> talkList = nearbyTalkService.list(queryWrapper);
        for (NearbyTalk nearbyTalk : talkList) {
            likeCount += nearbyTalk.getLikeNum();
        }

        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
        talkQueryWrapper.eq("uid", uidBy);
        long count = nearbyTalkService.count(talkQueryWrapper);
        myHomePageDto.setWorks(count);

        myHomePageDto.setMixunId(mixunId);
        myHomePageDto.setFanCount(fanCount);
        myHomePageDto.setFollowCount(followCount);
        myHomePageDto.setLikeCount(likeCount);
        return Result.success(myHomePageDto);
    }


    @ApiOperation("他人主页粉丝、关注信息")
    @PostMapping("/othersHomePage")
    public Result<MyHomePageDto> othersHomePage(@RequestHeader Map<String, String> headers, @RequestBody @Valid FollowIdParam param) {
        log.info("FollowApi.othersHomePage 执行了");
        Long uid = userService.getUidByToken(getToken(headers));
        Long uidBy = param.getUid();

        QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", uidBy);
        UserPrivacySettings settings = userPrivacySettingsService.getOne(settingsQueryWrapper);
        if (Objects.isNull(settings)) {
            UserPrivacySettings userPrivacySettings = new UserPrivacySettings();
            userPrivacySettings.setUid(uidBy);
            userPrivacySettingsService.save(userPrivacySettings);

            User byId = userService.getById(uidBy);
            QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uidBy);
            Userinfo userinfo = userinfoService.getOne(userinfoQueryWrapper);

            MyHomePageDto myHomePageDto = new MyHomePageDto();
            if (Objects.nonNull(userinfo)) {
                myHomePageDto.setUserinfo(userinfo);
            }

            Userinfo homePageDtoUserinfo = myHomePageDto.getUserinfo();
            QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uid).eq("related_uid", uidBy);
            UserContactBook book = userContactBookService.getOne(bookQueryWrapper);
            if (Objects.nonNull(book)) {
                if (book.getRemarkName() != null && !homePageDtoUserinfo.getNickname().equals(book.getRemarkName())) {
                    homePageDtoUserinfo.setNickname(book.getRemarkName());
                }
            }
            myHomePageDto.setUserinfo(homePageDtoUserinfo);
//            if (Objects.isNull(byId)) {
//                String mixun = IdGenerator.generate("mixun");
//                byId.setMixunId(mixun);
//                userService.updateById(byId);
//                userinfo.setMixunId(mixun);
//                userinfoService.updateById(userinfo);
//            }
            String mixunId = byId.getMixunId();
            QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
            followQueryWrapper.eq("follow_user_id", uidBy);
            long fanCount = followService.count(followQueryWrapper);

            QueryWrapper<Follow> QueryWrapper = new QueryWrapper<>();
            QueryWrapper.eq("user_id", uidBy);
            long followCount = followService.count(QueryWrapper);

            myHomePageDto.setMixunId(mixunId);
            myHomePageDto.setFanCount(fanCount);
            myHomePageDto.setFollowCount(followCount);
            return Result.success(myHomePageDto);
        } else {
            User byId = userService.getById(uidBy);
            QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uidBy);
            Userinfo userinfo = userinfoService.getOne(userinfoQueryWrapper);

            MyHomePageDto myHomePageDto = new MyHomePageDto();
            if (Objects.nonNull(userinfo)) {
                myHomePageDto.setUserinfo(userinfo);
            }

            Userinfo homePageDtoUserinfo = myHomePageDto.getUserinfo();
            QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uid).eq("related_uid", uidBy);
            UserContactBook book = userContactBookService.getOne(bookQueryWrapper);
            if (Objects.nonNull(book)) {
                if (book.getRemarkName() != null && !homePageDtoUserinfo.getNickname().equals(book.getRemarkName())) {
                    homePageDtoUserinfo.setNickname(book.getRemarkName());
                }
            }
            myHomePageDto.setUserinfo(homePageDtoUserinfo);

//            if (Objects.isNull(byId)) {
//                String mixun = IdGenerator.generate("mixun");
//                byId.setMixunId(mixun);
//                userService.updateById(byId);
//                userinfo.setMixunId(mixun);
//                userinfoService.updateById(userinfo);
//            }
            String mixunId =null;
            if (Objects.nonNull(byId)){
                if (Objects.nonNull(byId.getMixunId())){
                    mixunId = byId.getMixunId();
                }
            }

            QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<>();
            followQueryWrapper.eq("follow_user_id", uidBy);
            Long fanCount = followService.count(followQueryWrapper);

            QueryWrapper<Follow> QueryWrapper = new QueryWrapper<>();
            QueryWrapper.eq("user_id", uidBy);
            Long followCount = followService.count(QueryWrapper);

            Long likeCount = 0L;
            LambdaQueryWrapper<NearbyTalk> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.eq(Objects.nonNull(uidBy), NearbyTalk::getUid, uidBy);
            List<NearbyTalk> talkList = nearbyTalkService.list(queryWrapper);
            for (NearbyTalk nearbyTalk : talkList) {
                likeCount += nearbyTalk.getLikeNum();
            }


            Integer turnOffLikes = settings.getTurnOffLikes();
            Integer hideFollow = settings.getHideFollow();
            Integer hideFans = settings.getHideFans();

            myHomePageDto.setMixunId(mixunId);
            if (Objects.isNull(hideFans) || hideFans == 0) {
                myHomePageDto.setFanCount(fanCount);
            }
            if (Objects.isNull(hideFollow) || hideFollow == 0) {
                myHomePageDto.setFollowCount(followCount);
            }
            if (Objects.isNull(turnOffLikes) || turnOffLikes == 0) {
                myHomePageDto.setLikeCount(likeCount);
            }

            QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", uid);
            wrapper.eq("related_uid",uidBy);
            UserContactBook contactBook = userContactBookService.getOne(wrapper);
            if (Objects.nonNull(contactBook)) {
                myHomePageDto.setIsFriend(true);
            } else {
                myHomePageDto.setIsFriend(false);
            }

            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uid).eq("follow_user_id",uidBy);
            Follow follow = followService.getOne(followWrapper);
            if (Objects.nonNull(follow)) {
                myHomePageDto.setIsAttention(true);
            } else {
                myHomePageDto.setIsAttention(false);
            }
            return Result.success(myHomePageDto);
        }
    }

    @ApiOperation("共同关注")
    @PostMapping("/followCommons")
    public Result<List<Userinfo>> followCommons(@RequestHeader Map<String, String> headers,
                                                @RequestBody @Valid FollowIdParam param) {
        log.info("FollowApi.followCommons id={}", param.getUid());
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        String key = FOLLOW_PREFIX + uidBy;
        // 2.求交集
        String key2 = FOLLOW_PREFIX + param.getUid();
        // 获取 Redis 中的两个 set 集合
        RSet<String> set1 = redissonClient.getSet(key);
        RSet<String> set2 = redissonClient.getSet(key2);
        // 计算两个集合的交集
        set1.retainAll(set2);
        // 返回交集结果
        Set<String> intersect = set1.readAll();
        if (intersect == null || intersect.isEmpty()) {
            // 无交集
            return Result.success(Collections.emptyList());
        }
        // 3.解析id集合
        List<Long> ids = intersect.stream().map(Long::valueOf).collect(Collectors.toList());
        // 4.查询用户
//        List<UserDTO> users = userService.listByIds(ids)
//                .stream()
//                .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
//                .collect(Collectors.toList());


        return Result.success(Collections.emptyList());
    }

    @ApiOperation("密询之星首页")
    @PostMapping("/mixunStarHomepage")
    public Result<UserNewFocusReply> mixunStarHomepage(@RequestHeader Map<String, String> headers) {
        log.info("FollowApi.mixunStarHomepage");
        Long uidBy = userService.getUidByToken(getToken(headers));

        UserNewFocusReply userNewFocusReply = new UserNewFocusReply();
        User user = userService.getById(uidBy);
        Integer focusRewards = user.getFocusRewards();
        if (Objects.nonNull(focusRewards)){
            userNewFocusReply.setSecretMoney(focusRewards);
        }else {
            userNewFocusReply.setSecretMoney(0);
        }


        QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uidBy);
        Userinfo userinfo = userinfoService.getOne(userinfoQueryWrapper);
        if (Objects.nonNull(userinfo)) {
            userNewFocusReply.setUserinfo(userinfo);
        }

        // 获取当前日期的开始时间和结束时间
        LocalDateTime startOfDay = LocalDateTime.now().with(LocalTime.MIN); // 今天的 00:00:00
        LocalDateTime endOfDay = LocalDateTime.now().with(LocalTime.MAX);   // 今天的 23:59:59

        QueryWrapper<Follow> between = new QueryWrapper<Follow>().eq("follow_user_id", uidBy).between("create_time", startOfDay, endOfDay);
        long followCount = followService.count(between);
        userNewFocusReply.setFanNum((int) followCount);

        QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<Follow>().eq("follow_user_id", uidBy);
        long Count = followService.count(followQueryWrapper);
        userNewFocusReply.setCount((int) Count);

        QueryWrapper<NearbyTalk> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid", uidBy)
                .eq("open", 1);
        long count = nearbyTalkService.count(queryWrapper);
        userNewFocusReply.setWorksNum((int) count);

        return Result.success(userNewFocusReply);
    }


    @ApiOperation("密询之星趋势")
    @PostMapping("/mixunStarTendency")
    public Result<List<UserNewFocusDetailReply>> mixunStarTendency(@RequestHeader Map<String, String> headers) {
        log.info("FollowApi.mixunStarHomepage");
        Long uidBy = userService.getUidByToken(getToken(headers));

        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter formatter1 = DateTimeFormatter.ofPattern("MM月dd日");

        // 创建一个包含最近10天日期的集合
        List<String> recentDates = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            LocalDate date = today.minusDays(i);
            recentDates.add(date.format(formatter));
        }
        List<UserNewFocusDetailReply> userNewFocusDetailReplys = new ArrayList<>();
        for (String dateStr : recentDates) {
            UserNewFocusDetailReply userNewFocusDetailReply = new UserNewFocusDetailReply();
            LocalDate parsedDate = LocalDate.parse(dateStr, formatter);
            String format = parsedDate.format(formatter1);
            userNewFocusDetailReply.setDayTime(format);

            LocalDateTime startOfDay = parsedDate.atStartOfDay();
            LocalDateTime endOfDay = parsedDate.atTime(LocalTime.MAX);
            LocalDateTime newOfDay = LocalDateTime.now();


            QueryWrapper<NearbyTalk> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("uid", uidBy)
                    .eq("open", 1).between("create_time", startOfDay, endOfDay);
            long count = nearbyTalkService.count(queryWrapper);
            userNewFocusDetailReply.setCount((int) count);


            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("follow_user_id", uidBy).between("create_time", startOfDay, endOfDay);
            long countStart = followService.count(followWrapper);

            QueryWrapper<FollowCancel> cancelWrapper = new QueryWrapper<>();
            cancelWrapper.eq("cancel_user_id", uidBy).between("update_time", startOfDay, endOfDay);
            long countend = followCancelMapper.selectCount(cancelWrapper);

            userNewFocusDetailReply.setFanNum((int) (countStart - countend));
            userNewFocusDetailReplys.add(userNewFocusDetailReply);
        }
        return Result.success(userNewFocusDetailReplys);
    }


}
