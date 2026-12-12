package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.NearbyTalkLikeShareReply;
import com.ruoyi.mixun.dto.AdminUserInfoDto;
import com.ruoyi.mixun.dto.business.*;
import com.ruoyi.mixun.mapper.NearbyTalkMsgRewardMapper;
import com.ruoyi.mixun.mapper.ProductRewardsMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.util.MapUtil;
import com.ruoyi.mixun.util.arithmetic.RelateDTO;
import com.ruoyi.mixun.util.arithmetic.UserCF;
import com.ruoyi.mixun.util.baidu.BaiduAuditUtil;
import com.ruoyi.mixun.util.baidu.CheckResult;
import com.ruoyi.mixun.vo.business.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.*;
import org.redisson.client.protocol.ScoredEntry;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.ruoyi.mixun.common.constant.RedisKeys.NEARBY_TALK_FEED_KEY;

@Slf4j
@Api(tags = "附近说说")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.NearbyTalkApi")
@RequestMapping("/mixun/api/nearbyTalk")
public class NearbyTalkApi extends BaseApi {

    @Autowired
    private IUserService userService;
    //    说说
    @Autowired
    private INearbyTalkService nearbyTalkService;
    //    说说评论
    @Autowired
    private INearbyTalkCommentService nearbyTalkCommentService;
    //    说说分享
    @Autowired
    private INearbyTalkLikeShareService nearbyTalkLikeShareService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private OssProperties ossProperties;
    //    事件
    @Autowired
    private IEventTrackLogService eventTrackLogService;
    //    说说消息
    @Autowired
    private INearbyTalkMsgService nearbyTalkMsgService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private com.ruoyi.mixun.integration.MixunNearbyPublishingPolicy publishingPolicy;
    @Autowired
    private com.ruoyi.mixun.integration.MixunTalkVisibility talkVisibility;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private IUserPrivacySettingsService userPrivacySettingsService;
    @Autowired
    private INearbyTalkRewardService nearbyTalkRewardService;
    @Autowired
    private ProductRewardsMapper productRewardsMapper;
    @Autowired
    private IProductCommonService productCommonService;
    @Autowired
    private IFollowService followService;
    @Autowired
    private IChatUserListService chatUserListService;
    @Autowired
    private NearbyTalkMsgRewardMapper nearbyTalkMsgRewardMapper;
    @Autowired
    private UserWalletLogDao walletLogDao;
    @Autowired
    private IChatCircleService chatCircleService;
    @Autowired
    private INearbyTalkGroupService nearbyTalkGroupService;


    private <T extends PageParamRequest> T candidatePage(T original, int page, int size, Class<T> type) {
        T copy = BeanUtil.toBean(original, type);
        copy.setPage(page); copy.setSize(size); return copy;
    }
    private List<NearbyTalk> visiblePage(Integer page, Integer size, Long viewer,
            java.util.function.BiFunction<Integer, Integer, List<NearbyTalk>> fetch) {
        return com.ruoyi.mixun.integration.MixunVisibleTalkPager.page(page, size, fetch, talk -> canViewTalk(talk, viewer));
    }

    private boolean canViewTalk(NearbyTalk talk, Long viewer) {
        Set<Long> seen = new HashSet<>();
        while (talk != null) {
            if (!talkVisibility.canView(talk, viewer)) return false;
            if (talk.getForwardId() == null) return true;
            if (!seen.add(talk.getForwardId())) return false;
            talk = nearbyTalkService.getById(talk.getForwardId());
        }
        return false;
    }

    private void afterPublishingCommit(Runnable action) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override public void afterCommit() {
                            try { action.run(); }
                            catch (RuntimeException ex) { log.warn("说说已保存，缓存或粉丝提示更新失败：{}", ex.getClass().getSimpleName()); }
                        }
                    });
        } else {
            action.run();
        }
    }

    @PostMapping("/publishingPolicy")
    public Result<Map<String, Object>> publishingPolicy() {
        return Result.success(publishingPolicy.describe());
    }

    @ApiOperation("说说添加~")
    @PostMapping("/save")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> save(@RequestHeader Map<String, String> headers,
                             @RequestBody @Valid NearbyTalkSaveParam param) throws Exception {
        log.info("NearbyTalkApi.save param={}", param);
//        校验内容、图片
        String content = param.getContent();
        String img = param.getImg();
        String rejection = publishingPolicy.rejectionReason(content, img);
        if (rejection != null) return Result.failure(rejection);

        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
        String longitude = param.getLongitude();
        if (StringUtils.isNotBlank(longitude)) {
//            String add = MapUtil.getAdd(longitude, param.getLatitude());
//            nearbyTalk.setAddress(add);
        }
        nearbyTalk.setUid(uid);
        nearbyTalk.setStatus(1);
        if (!nearbyTalkService.save(nearbyTalk)) throw new com.ruoyi.mixun.exception.CustomException("说说保存失败");
        RMap<String, List<NearbyTalkListReply>> map = redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
        afterPublishingCommit(map::clear);
        return publishingPolicy.success();
    }

//    @ApiOperation("说说添加V2-添加权限")
//    @PostMapping("/saveV2")
//    public Result<Void> saveV2(@RequestHeader Map<String, String> headers,
//                               @RequestBody @Valid NearbyTalkSaveParam param) throws Exception {
//        log.info("NearbyTalkApi.saveV2 param={}", param);
////        校验内容、图片
//        String content = param.getContent();
//        String img = param.getImg();
//        CheckResult checkResult = baiduAuditUtil.textCheck(content);
//        if (!checkResult.getIsPass()) {
//            return Result.failure(checkResult.getMsg());
//        }
//        String[] images = img.split(",");
//        for (String image : images) {
//            if (StringUtils.isNotBlank(image)) {
//                CheckResult checkResult1 = baiduAuditUtil.textImg(image);
//                log.info("图片审核通过 checkResult1={}", checkResult1);
//                if (!checkResult1.getIsPass()) {
//                    return Result.failure(checkResult.getMsg());
//                }
//            }
//        }
//
//        Long uid = userService.getUidByToken(getToken(headers));
//        NearbyTalk nearbyTalk = new NearbyTalk();
//        BeanUtil.copyProperties(param, nearbyTalk);
//        String longitude = param.getLongitude();
//        if (StringUtils.isNotBlank(longitude)) {
////            String add = MapUtil.getAdd(longitude, param.getLatitude());
////            nearbyTalk.setAddress(add);
//        }
//        nearbyTalk.setUid(uid);
//        nearbyTalk.setStatus(1);
//        nearbyTalkService.save(nearbyTalk);
//        RMap<String, List<NearbyTalkListReply>> map = redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
//        map.clear();
//        return Result.success();
//    }


    @ApiOperation("说说添加V3-关注推送")
    @PostMapping("/saveV3")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> saveV3(@RequestHeader Map<String, String> headers,
                               @RequestBody @Valid NearbyTalkSaveParam param) throws Exception {
        log.info("NearbyTalkApi.saveV3 param={}", param);
//        校验内容、图片
        String content = param.getContent();
        String img = param.getImg();
        String rejection = publishingPolicy.rejectionReason(content, img);
        if (rejection != null) return Result.failure(rejection);

        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);

        String longitude = param.getLongitude();
//        if (StringUtils.isNotBlank(longitude)) {
//            String add = MapUtil.getAdd(longitude, param.getLatitude());
//            nearbyTalk.setAddress(add);
//        }
        nearbyTalk.setUid(uid);

        String circleId = param.getOnlyCircle();
        if (StringUtils.isNotBlank(circleId)){
            nearbyTalk.setOnlyCircle(circleId);
        }
        nearbyTalk.setStatus(1);
        if (!nearbyTalkService.save(nearbyTalk)) throw new com.ruoyi.mixun.exception.CustomException("说说保存失败");

        afterPublishingCommit(() -> {
        // 3.查询笔记作者的所有粉丝 select * from tb_follow where follow_user_id = ?
        List<Follow> follows = followService.query().eq("follow_user_id", uid).list();
        // 4.推送笔记id给所有粉丝
        for (Follow follow : follows) {
            // 4.1.获取粉丝id
            Long userId = follow.getUserId();
            // 4.2.推送
            String key = NEARBY_TALK_FEED_KEY + userId;
            RScoredSortedSet<String> sortedSet = redissonClient.getScoredSortedSet(key);

            sortedSet.add(System.currentTimeMillis(), nearbyTalk.getId().toString());
        }
        });
        return publishingPolicy.success();
    }


    @ApiOperation("说说查看权限修改")
    @PostMapping("/ModifyAuthority")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> ModifyAuthority(@RequestHeader Map<String, String> headers,
                               @RequestBody @Valid NearbyTalkModifyParam param) throws Exception {
        log.info("NearbyTalkApi.ModifyAuthority param={}", param);

        Long uid = userService.getUidByToken(getToken(headers));

        NearbyTalk byId = nearbyTalkService.getById(param.getId());
        if (byId == null || !uid.equals(byId.getUid())) return Result.failure("说说不存在或无权修改");
        if (Objects.isNull(byId)){
            return Result.failure("说说不存在");
        }

        UpdateWrapper<NearbyTalk> updateWrapper = new UpdateWrapper<NearbyTalk>().eq("id", param.getId()).eq("uid", uid)
                .set("only_oneself", 0).set("only_fans", 0).set("only_circle", null)
                .set("member_level", null).set("not_anyone_see", null).set("anyone_see", null);
        if (StringUtils.isNotBlank(param.getNotAnyoneSee())) updateWrapper.set("not_anyone_see", param.getNotAnyoneSee());
        else if (StringUtils.isNotBlank(param.getAnyoneSee())) updateWrapper.set("anyone_see", param.getAnyoneSee());
        else if (param.getOnlyOneself() != null && param.getOnlyOneself() != 0) updateWrapper.set("only_oneself", param.getOnlyOneself());
        else if (param.getOnlyFans() != null && param.getOnlyFans() != 0) updateWrapper.set("only_fans", param.getOnlyFans());
        else if (param.getMemberLevel() != null) updateWrapper.set("member_level", param.getMemberLevel());
        else if (StringUtils.isNotBlank(param.getOnlyCircle())) updateWrapper.set("only_circle", param.getOnlyCircle());
        if (param.getOpen() != null) updateWrapper.set("open", param.getOpen());
        if (!nearbyTalkService.update(updateWrapper)) return Result.failure("修改失败");

        return Result.success();
    }



    @ApiOperation("关注说说列表")
    @PostMapping("/focusNearbyTalkList")
    public Result<NearbyTalkFocusListReply> focusNearbyTalkList(@RequestHeader Map<String, String> headers,
                                                                @RequestBody @Valid NearbyTalkFocusParam param) {
        log.info("NearbyTalkApi.focusNearbyTalkList param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Integer page = param.getPage();
        Integer size = param.getSize();
        // 1.获取当前用户
        Long uidBy = userService.getUidByToken(getToken(headers));
        // 2.查询收件箱 ZREVRANGEBYSCORE key Max Min LIMIT offset count
        String key = NEARBY_TALK_FEED_KEY + uidBy;
        RScoredSortedSet<String> scoredSortedSet = redissonClient.getScoredSortedSet(key);
        Long max = param.getMinTime();
//        long max = System.currentTimeMillis(); // 当前时间戳
        int offset = (page - 1) * size; // 从第0个结果开始
        // 使用Collection类型来接收返回值
        Collection<ScoredEntry<String>> scoredEntries = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page, size,
                (p,n) -> new ArrayList<>(scoredSortedSet.entryRangeReversed(0, true, max, true, (p-1)*n, n)),
                ScoredEntry::getValue, entry -> canViewTalk(nearbyTalkService.getById(Long.valueOf(entry.getValue())), uidBy));
        // 3.非空判断
        if (scoredEntries == null || scoredEntries.isEmpty()) {
            return Result.success(new NearbyTalkFocusListReply());
        }
        // 4. 解析数据：blogId、minTime（时间戳）、offset
        List<Long> ids = new ArrayList<>(scoredEntries.size());
        long minTime = 0;
        int os = 1;
        for (ScoredEntry<String> entry : scoredEntries) {
            // 4.1. 获取id
            ids.add(Long.valueOf(entry.getValue()));
            // 4.2. 获取分数(时间戳）
            long time = entry.getScore().longValue();
            if (time == minTime) {
                os++;
            } else {
                minTime = time;
                os = 1;
            }
        }
        NearbyTalkFocusListReply reply = new NearbyTalkFocusListReply();
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (Long id : ids) {
            NearbyTalk talk = nearbyTalkService.getById(id);
            if (!canViewTalk(talk, uidBy)) continue;

            if (Objects.nonNull(talk)) {
                NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
                BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            查询用户信息
                Long uid = talk.getUid();
                Userinfo userinfo = userinfoService.selectByUid(uid);
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                nearbyTalkListReply.setUserinfo(userinfo);
                nearbyTalkListReply.setIsLike(false);
//         点赞分享表
                NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
                nearbyTalkLikeShare.setTalkId(talk.getId());
                nearbyTalkLikeShare.setUid(uid);
                nearbyTalkLikeShare.setType(1);
                List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
                if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);

                // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
                Long count = followService.query().eq("user_id", uidBy).eq("follow_user_id", uid).count();
                // 3.判断
                if (count > 0) {
                    nearbyTalkListReply.setIsFollow(true);
                } else {
                    nearbyTalkListReply.setIsFollow(false);
                }

                StringBuilder top3 = new StringBuilder();
// 查询前三名奖励记录
                QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                        .eq("talk_id", talk.getId())
                        .orderByDesc("coin_amount")
                        .last("LIMIT 3");
                List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
// 获取前三名用户的UID列表
                List<Long> uidList = nearbyTalkRewardList.stream()
                        .map(NearbyTalkReward::getUid)
                        .collect(Collectors.toList());
                List<String> gift = Lists.newArrayList();
                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                        QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkMsgReward>().eq("related_uid", uid).eq("talk_id", talk.getId()).orderByDesc("money").last("limit 1");
                        NearbyTalkMsgReward nearbyTalkMsgReward = nearbyTalkMsgRewardMapper.selectOne(rewardQueryWrapper);
                        if (nearbyTalkMsgReward != null) {
                            gift.add(nearbyTalkMsgReward.getIcon());
                        }
                    }
                    nearbyTalkListReply.setGifts(gift);
                } else {
                    // 查询前三名点赞记录
                    QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                            .eq("talk_id", talk.getId())
                            .eq("type", 1)
                            .isNull("comment_id")
                            .orderByAsc("create_time")
                            .last("LIMIT 3");
                    List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                    // 获取前三名用户的UID列表
                    uidList = nearbyTalkLikeShareList.stream()
                            .map(NearbyTalkLikeShare::getUid)
                            .collect(Collectors.toList());

                    if (!uidList.isEmpty()) {
                        for (Long userId : uidList) {
                            Userinfo userinfoBy = userinfoService.selectByUid(userId);
                            if (userinfo != null) {
                                top3.append(userinfoBy.getNickname()).append("、");
                            }
                        }
                    }
                }
                if (top3.length() > 0) {
                    top3.setLength(top3.length() - 1); // Remove the last "、"
                }
                nearbyTalkListReply.setTop3(top3.toString());
                list.add(nearbyTalkListReply);

                //浏览量
                if (uid.equals(talk.getUid())) {
                    talk.setPv(talk.getPv() + 1);
                    nearbyTalkService.updateById(talk);
                }
            }

        }
        reply.setNearbyTalkListReplies(list);
        reply.setOs(os);
        reply.setMinTime(minTime);

        return Result.success(reply);
    }

//    @ApiOperation("附近说说~")
//    @PostMapping("/nearbyTalkList")
//    public Result<List<NearbyTalkListReply>> nearbyTalkList(@RequestHeader Map<String, String> headers,
//                                                            @RequestBody @Valid NearbyTalkPageParam param) {
//        log.info("NearbyTalkApi.nearbyTalkList param={}", param);
//
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
////        1、接收参数
//        NearbyTalk nearbyTalk = new NearbyTalk();
//        BeanUtil.copyProperties(param, nearbyTalk);
//
//        List<NearbyTalk> page = nearbyTalkService.getPage(nearbyTalk, param.getPage(), param.getSize(), param.getSortType(), null);
//        List<NearbyTalkListReply> list = Lists.newArrayList();
//        for (NearbyTalk talk : page) {
//            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
//            BeanUtil.copyProperties(talk, nearbyTalkListReply);
////            查询用户信息
//            Long uid = talk.getUid();
//            Userinfo userinfo = userinfoService.selectByUid(uid);
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            nearbyTalkListReply.setUserinfo(userinfo);
//            nearbyTalkListReply.setIsLike(false);
////         点赞分享表
//            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
//            nearbyTalkLikeShare.setTalkId(talk.getId());
//            nearbyTalkLikeShare.setUid(uid);
//            nearbyTalkLikeShare.setType(1);
//            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
//            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);
//            list.add(nearbyTalkListReply);
//
//            //浏览量
//            if (uid.equals(talk.getUid())) {
//                talk.setPv(talk.getPv() + 1);
//                nearbyTalkService.updateById(talk);
//            }
//        }
//
//        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
//        return Result.success(list);
//    }


    @ApiOperation("附近说说~")
    @PostMapping("/nearbyTalkList")
    public Result<List<NearbyTalkListReply>> nearbyTalkList(@RequestHeader Map<String, String> headers,
                                                            @RequestBody @Valid NearbyTalkPageParam param) {
        log.info("NearbyTalkApi.nearbyTalkList param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        1、接收参数
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
//        if (null == param.getContent() && null == param.getLatitude() && null == param.getLongitude()) {
//            //        TODO 添加缓存
////            if (map.containsKey(pageKey)) {
////                List<NearbyTalkListReply> listReplies = map.get(pageKey);
////                log.info("NearbyTalkApi.nearbyTalkList listReplies={}", listReplies);
////                return Result.success(listReplies);
////            }
//            RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
//            log.info("NearbyTalkApi.search param.getContent(): {}", param.getContent());
//            hotSearchSet.addScore(param.getContent(), 1);  //增加搜索次数，每次增加1
//
//        }
        if (null != param.getContent() && null == param.getLatitude() && null == param.getLongitude()) {
            //        TODO 添加缓存
//            if (map.containsKey(pageKey)) {
//                List<NearbyTalkListReply> listReplies = map.get(pageKey);
//                log.info("NearbyTalkApi.nearbyTalkList listReplies={}", listReplies);
//                return Result.success(listReplies);
//            }
            RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
            log.info("NearbyTalkApi.search param.getContent(): {}", param.getContent());
            hotSearchSet.addScore(param.getContent(), 1);  //增加搜索次数，每次增加1
        }
//        List<NearbyTalk> page = nearbyTalkService.getPage(nearbyTalk, param.getPage(), param.getSize(), param.getSortType(), null);
        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uidBy, (p, n) -> nearbyTalkService.getPageV2(nearbyTalk, candidatePage(param, p, n, NearbyTalkPageParam.class)));
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uidBy)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            查询用户信息
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            nearbyTalkListReply.setIsLike(false);
//         点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);
            list.add(nearbyTalkListReply);

            //浏览量
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }
        }

//        if (null == param.getContent() && null == param.getLatitude() && null == param.getLongitude()) {
//            map.put(pageKey, list);
//        }
        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
        return Result.success(list);
    }

    @ApiOperation("转发说说")
    @PostMapping("/forwardSave")
    public Result<Void> forwardSave(@RequestHeader Map<String, String> headers,
                                    @RequestBody @Valid NearbyTalkForwardParam param) {
        log.info("NearbyTalkApi.forwardSave param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long id = param.getId();
        NearbyTalk byId = nearbyTalkService.getById(id);
        if (!canViewTalk(byId, uid)) return Result.failure("说说不存在或无权访问");
        if (Objects.isNull(byId)){
            return Result.failure("该说说不存在");
        }
        if (byId.getUid().equals(uid)){
            return Result.failure("不能转发自己的说说");
        }

        String content = param.getContent();
        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
        talkQueryWrapper.eq("uid", uid);
        talkQueryWrapper.eq("forward_id", id);
        long count = nearbyTalkService.count(talkQueryWrapper);
        if (count > 0) {
            return Result.failure("您已经转发过该说说了");
        }

        NearbyTalk nearbyTalk = new NearbyTalk();
        nearbyTalk.setUid(uid);
        nearbyTalk.setContent(content);
        nearbyTalk.setForwardId(id);
        nearbyTalk.setStatus(1);
        nearbyTalk.setTurnOffRewards(1);
        nearbyTalk.setLatitude(param.getLatitude());
        nearbyTalk.setLongitude(param.getLongitude());
        nearbyTalkService.save(nearbyTalk);
        return Result.success();
    }


    @ApiOperation("附近说说列表V2-只查询分页")
    @PostMapping("/nearbyTalkListV2")
    public Result<List<NearbyTalkListReply>> nearbyTalkListV2(@RequestHeader Map<String, String> headers,
                                                              @RequestBody @Valid NearbyTalkPageV1Param param) {
        log.info("NearbyTalkApi.nearbyTalkListV2 param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        1、接收参数
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
//        RMap<String, List<NearbyTalkListReply>> map = redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
//        String pageKey = param.getPage() + ":" + param.getSize();
//        if (null == param.getLatitude() && null == param.getLongitude()) {
//            //        TODO 添加缓存
//            if (map.containsKey(pageKey)) {
//                List<NearbyTalkListReply> listReplies = map.get(pageKey);
//                log.info("NearbyTalkApi.nearbyTalkList listReplies={}", listReplies);
//                return Result.success(listReplies);
//            }
//        }

        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uidBy, (p, n) -> nearbyTalkService.getPageV3(nearbyTalk, candidatePage(param, p, n, NearbyTalkPageV1Param.class), uidBy));
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uidBy)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            查询用户信息
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            nearbyTalkListReply.setIsLike(false);
//         点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uidBy);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);

            // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
            Long count = followService.query().eq("user_id", uidBy).eq("follow_user_id", uid).count();
            // 3.判断
            if (count > 0) {
                nearbyTalkListReply.setIsFollow(true);
            } else {
                nearbyTalkListReply.setIsFollow(false);
            }

            StringBuilder top3 = new StringBuilder();
// 查询前三名奖励记录
            QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                    .eq("talk_id", talk.getId())
                    .eq("anonymity", 0)
                    .orderByDesc("coin_amount")
                    .last("LIMIT 3");
            List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
// 获取前三名用户的UID列表
            List<Long> uidList = nearbyTalkRewardList.stream()
                    .map(NearbyTalkReward::getUid)
                    .collect(Collectors.toList());
            List<String> gift = Lists.newArrayList();
            if (!uidList.isEmpty()) {
                for (Long userId : uidList) {
                    Userinfo userinfoBy = userinfoService.selectByUid(userId);
                    if (userinfo != null) {
                        top3.append(userinfoBy.getNickname()).append("、");
                    }
                    QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkMsgReward>().eq("related_uid", uid).eq("talk_id", talk.getId()).orderByDesc("money").last("limit 1");
                    NearbyTalkMsgReward nearbyTalkMsgReward = nearbyTalkMsgRewardMapper.selectOne(rewardQueryWrapper);
                    if (nearbyTalkMsgReward != null) {
                        gift.add(nearbyTalkMsgReward.getIcon());
                    }
                }
                nearbyTalkListReply.setGifts(gift);
            } else {
                // 查询前三名点赞记录
                QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                        .eq("talk_id", talk.getId())
                        .eq("type", 1)
                        .isNull("comment_id")
                        .orderByAsc("create_time")
                        .last("LIMIT 3");
                List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                // 获取前三名用户的UID列表
                uidList = nearbyTalkLikeShareList.stream()
                        .map(NearbyTalkLikeShare::getUid)
                        .collect(Collectors.toList());

                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                    }
                }
            }
            if (top3.length() > 0) {
                top3.setLength(top3.length() - 1); // Remove the last "、"
            }
            nearbyTalkListReply.setTop3(top3.toString());
            list.add(nearbyTalkListReply);

            //浏览量
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }
        }
//        if (null == param.getLatitude() && null == param.getLongitude()) {
//            map.put(pageKey, list);
//        }
//        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
        return Result.success(list);
    }


    @ApiOperation("说说推荐列表")
    @PostMapping("/nearbyTalkRecommend")
    public Result<List<NearbyTalkListReply>> nearbyTalkRecommend(@RequestHeader Map<String, String> headers) {
//        log.info("NearbyTalkApi.nearbyTalkRecommend param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        // 用户的哪些行为可以认为他跟商品产生了关系？点赞、评论、打赏、转发待做
        // 1. 获取所有的点赞信息
        List<NearbyTalkLikeShare> allLikes = nearbyTalkLikeShareService.list();

        // 2. 获取所有的评论信息
        List<NearbyTalkComment> allComments = nearbyTalkCommentService.list();
        // 3. 获取所有的打赏信息
        List<NearbyTalkReward> allRewards = nearbyTalkRewardService.list();

        // 5. 获取所有的用户信息
        List<Userinfo> allUsers = userinfoService.list();
        // 6. 获取所有的说说信息
        List<NearbyTalk> allTalks = nearbyTalkService.list().stream().filter(talk -> canViewTalk(talk, uidBy)).collect(Collectors.toList());

        // 定义一个存储每个商品和每个用户关系的List
        List<RelateDTO> data = new ArrayList<>();
        // 定义一个存储最后返回给前端的商品List
        List<NearbyTalk> recommendResult;

        // 创建一个栅栏，等待所有的异步处理都结束后，再往下走
        CountDownLatch countDownLatch = new CountDownLatch(allTalks.size() * allUsers.size());
        // 创建一个线程池
        ExecutorService threadPool = Executors.newCachedThreadPool();
        for (NearbyTalk talk : allTalks) {
            Long talkId = talk.getId();
            for (Userinfo userinfo : allUsers) {
                threadPool.execute(() -> {
                    Long userId = userinfo.getId();
                    int index = 1;
                    // 1. 判断该用户有没有点赞该商品，收藏的权重我们给 1
                    Optional<NearbyTalkLikeShare> collectOptional = allLikes.stream().filter(x -> x.getTalkId().equals(talkId) && x.getUid().equals(userId)).findFirst();
                    if (collectOptional.isPresent()) {
                        index += 1;
                    }
                    // 2. 判断该用户有没有给该评论作品，权重我们给 2
                    Optional<NearbyTalkComment> cartOptional = allComments.stream().filter(x -> x.getTalkId().equals(talkId) && x.getUid().equals(userId)).findFirst();
                    if (cartOptional.isPresent()) {
                        index += 2;
                    }
                    // 3. 判断该用户有没有打赏该作品，订单的权重我们给 3
                    Optional<NearbyTalkReward> ordersOptional = allRewards.stream().filter(x -> x.getTalkId().equals(talkId) && x.getUid().equals(userId)).findFirst();
                    if (ordersOptional.isPresent()) {
                        index += 3;
                    }
                    if (index > 1) {
                        RelateDTO relateDTO = new RelateDTO(userId, talkId, index);
                        data.add(relateDTO);
                    }
                    countDownLatch.countDown();
                });
            }
        }

        try {
            countDownLatch.await();
            threadPool.shutdown();
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            // 数据准备结束后，就把这些数据一起喂给这个推荐算法
            List<Long> talkIds = UserCF.recommend(uidBy, data);
            log.info("数据：UserCF.recommend param={}", data);
            log.info("推荐结果：UserCF.recommend result={}", talkIds);
            // 把商品id转换成商品
            recommendResult = talkIds.stream().map(talkId -> allTalks.stream()
                            .filter(x -> x.getId().equals(talkId)).findFirst().orElse(null))
                    .limit(10).collect(Collectors.toList());
        }

//        if (CollectionUtil.isEmpty(recommendResult)) {
//            // 随机给它推荐10个
//
//        }
//        if (recommendResult.size() < 10) {
//            int num = 10 - recommendResult.size();
//            List<NearbyTalk> list = getRandomGoods(num);
//
//        }

        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : recommendResult) {
            if (!canViewTalk(talk, uidBy)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            查询用户信息
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            nearbyTalkListReply.setIsLike(false);
//         点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);

            // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
            Long count = followService.query().eq("user_id", uidBy).eq("follow_user_id", uid).count();
            // 3.判断
            if (count > 0) {
                nearbyTalkListReply.setIsFollow(true);
            } else {
                nearbyTalkListReply.setIsFollow(false);
            }

            StringBuilder top3 = new StringBuilder();
// 查询前三名奖励记录
            QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                    .eq("talk_id", talk.getId())
                    .eq("anonymity",0)
                    .orderByDesc("coin_amount")
                    .last("LIMIT 3");
            List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
// 获取前三名用户的UID列表
            List<Long> uidList = nearbyTalkRewardList.stream()
                    .map(NearbyTalkReward::getUid)
                    .collect(Collectors.toList());
            List<String> gift = Lists.newArrayList();
            if (!uidList.isEmpty()) {
                for (Long userId : uidList) {
                    Userinfo userinfoBy = userinfoService.selectByUid(userId);
                    if (userinfo != null) {
                        top3.append(userinfoBy.getNickname()).append("、");
                    }
                    QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkMsgReward>().eq("related_uid", uid).eq("talk_id", talk.getId()).orderByDesc("money").last("limit 1");
                    NearbyTalkMsgReward nearbyTalkMsgReward = nearbyTalkMsgRewardMapper.selectOne(rewardQueryWrapper);
                    if (nearbyTalkMsgReward!= null) {
                        gift.add(nearbyTalkMsgReward.getIcon());
                    }
                }
                nearbyTalkListReply.setGifts(gift);
            } else {
                // 查询前三名点赞记录
                QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                        .eq("talk_id", talk.getId())
                        .eq("type", 1)
                        .isNull("comment_id")
                        .orderByAsc("create_time")
                        .last("LIMIT 3");
                List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                // 获取前三名用户的UID列表
                uidList = nearbyTalkLikeShareList.stream()
                        .map(NearbyTalkLikeShare::getUid)
                        .collect(Collectors.toList());

                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                    }
                }
            }
            if (top3.length() > 0) {
                top3.setLength(top3.length() - 1); // Remove the last "、"
            }
            nearbyTalkListReply.setTop3(top3.toString());
            list.add(nearbyTalkListReply);

            //浏览量
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }
        }
        return Result.success(list);
    }


    @ApiOperation("附近说说列表V3-添加转发说说")
    @PostMapping("/nearbyTalkListForward")
    public Result<List<NearbyTalkListReply>> nearbyTalkListForward(@RequestHeader Map<String, String> headers,
                                                                   @RequestBody @Valid NearbyTalkPageV1Param param) {
        log.info("NearbyTalkApi.nearbyTalkListForward param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        1、接收参数
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);

        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uidBy, (p, n) -> nearbyTalkService.getPageV3(nearbyTalk, candidatePage(param, p, n, NearbyTalkPageV1Param.class), uidBy));
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uidBy)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            查询用户信息
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            nearbyTalkListReply.setIsLike(false);
//         点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);

            // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
            Long count = followService.query().eq("user_id", uidBy).eq("follow_user_id", uid).count();
            // 3.判断
            if (count > 0) {
                nearbyTalkListReply.setIsFollow(true);
            } else {
                nearbyTalkListReply.setIsFollow(false);
            }

            StringBuilder top3 = new StringBuilder();


            if (Objects.isNull(talk.getForwardId())) {
                // 查询前三名奖励记录
                QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                        .eq("talk_id", talk.getId()).eq("anonymity", 0)
                        .orderByDesc("coin_amount")
                        .last("LIMIT 3");
                List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
                // 获取前三名用户的UID列表
                List<Long> uidList = nearbyTalkRewardList.stream()
                        .map(NearbyTalkReward::getUid)
                        .collect(Collectors.toList());
                List<String> gift = Lists.newArrayList();
                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                        QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkMsgReward>().eq("related_uid", uid).eq("talk_id", talk.getId()).orderByDesc("money").last("limit 1");
                        NearbyTalkMsgReward nearbyTalkMsgReward = nearbyTalkMsgRewardMapper.selectOne(rewardQueryWrapper);
                        if (nearbyTalkMsgReward != null) {
                            gift.add(nearbyTalkMsgReward.getIcon());
                        }
                    }
                    nearbyTalkListReply.setGifts(gift);
                } else {
                    // 查询前三名点赞记录
                    QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                            .eq("talk_id", talk.getId())
                            .eq("type", 1)
                            .isNull("comment_id")
                            .orderByAsc("create_time")
                            .last("LIMIT 3");
                    List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                    // 获取前三名用户的UID列表
                    uidList = nearbyTalkLikeShareList.stream()
                            .map(NearbyTalkLikeShare::getUid)
                            .collect(Collectors.toList());

                    if (!uidList.isEmpty()) {
                        for (Long userId : uidList) {
                            Userinfo userinfoBy = userinfoService.selectByUid(userId);
                            if (userinfo != null) {
                                top3.append(userinfoBy.getNickname()).append("、");
                            }
                        }
                    }
                }
                if (top3.length() > 0) {
                    top3.setLength(top3.length() - 1); // Remove the last "、"
                }
            } else {
                Long talkForwardId = talk.getForwardId();
                // 查询前三名奖励记录
                QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                        .eq("talk_id", talkForwardId).eq("anonymity", 0)
                        .orderByDesc("coin_amount")
                        .last("LIMIT 3");
                List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
                // 获取前三名用户的UID列表
                List<Long> uidList = nearbyTalkRewardList.stream()
                        .map(NearbyTalkReward::getUid)
                        .collect(Collectors.toList());
                List<String> gift = Lists.newArrayList();
                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                        QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkMsgReward>().eq("related_uid", uid).eq("talk_id", talk.getId()).orderByDesc("money").last("limit 1");
                        NearbyTalkMsgReward nearbyTalkMsgReward = nearbyTalkMsgRewardMapper.selectOne(rewardQueryWrapper);
                        if (nearbyTalkMsgReward != null) {
                            gift.add(nearbyTalkMsgReward.getIcon());
                        }
                    }
                    nearbyTalkListReply.setGifts(gift);
                } else {
                    // 查询前三名点赞记录
                    QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                            .eq("talk_id", talkForwardId)
                            .eq("type", 1)
                            .isNull("comment_id")
                            .orderByAsc("create_time")
                            .last("LIMIT 3");
                    List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                    // 获取前三名用户的UID列表
                    uidList = nearbyTalkLikeShareList.stream()
                            .map(NearbyTalkLikeShare::getUid)
                            .collect(Collectors.toList());

                    if (!uidList.isEmpty()) {
                        for (Long userId : uidList) {
                            Userinfo userinfoBy = userinfoService.selectByUid(userId);
                            if (userinfo != null) {
                                top3.append(userinfoBy.getNickname()).append("、");
                            }
                        }
                    }
                }
                if (top3.length() > 0) {
                    top3.setLength(top3.length() - 1); // Remove the last "、"
                }
            }

            nearbyTalkListReply.setTop3(top3.toString());
            Long forwardId = talk.getForwardId();
            if (forwardId != null) {
                NearbyTalk forward = nearbyTalkService.getById(forwardId);
                if (Objects.nonNull(forward)) {
                    nearbyTalkListReply.setForwardContent(forward.getContent());
                    nearbyTalkListReply.setForwardImg(forward.getImg());

                    Userinfo userinfo1 = userinfoService.selectByUid(forward.getUid());
                    String nickname = userinfo1.getNickname();
                    nearbyTalkListReply.setForwardName(nickname);
                }
            }

            list.add(nearbyTalkListReply);

            //浏览量
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }
        }
//        if (null == param.getLatitude() && null == param.getLongitude()) {
//            map.put(pageKey, list);
//        }
//        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
        return Result.success(list);
    }

    @ApiOperation("说说详情")
    @PostMapping("/detail")
    public Result<NearbyTalkDetailReply> detail(@RequestHeader Map<String, String> headers,
                                                @RequestBody @Valid NearbyTalkParam param) {
        log.info("NearbyTalkApi.detail param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long id = param.getId();
//        1、根据id查询说说
        NearbyTalk byId = nearbyTalkService.getById(id);
        if (!canViewTalk(byId, uid)) return Result.failure("说说不存在或无权访问");
        if (Objects.isNull(byId)) {
            return Result.failure("说说不存在");
        }
        if (Objects.isNull(byId.getForwardId())) {
            Long talkUid = byId.getUid();
            //说说详情
            NearbyTalkDetailReply nearbyTalkDetailReply = new NearbyTalkDetailReply();
            nearbyTalkDetailReply.setNearbyTalk(byId);
            if (!uid.equals(talkUid)) {
//            浏览量+1
                byId.setPv(byId.getPv() + 1);
                nearbyTalkService.updateById(byId);
            }

            //2、说说回复
            List<NearbyTalkCommentListReply> commentList = Lists.newArrayList();
            NearbyTalkComment nearbyTalkComment = new NearbyTalkComment();
//        根据说说id查说说的评论
            nearbyTalkComment.setTalkId(id);
            List<NearbyTalkComment> list = nearbyTalkCommentService.getList(nearbyTalkComment);
            for (NearbyTalkComment talkComment : list) {
                NearbyTalkCommentListReply commentListReply = new NearbyTalkCommentListReply();
                BeanUtil.copyProperties(talkComment, commentListReply);

                Long uidComment = talkComment.getUid();
                Userinfo userinfo = userinfoService.selectByUid(uidComment);
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                commentListReply.setUserinfo(userinfo);
                //是否已点赞（点赞分享表）
                NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
//
                nearbyTalkLikeShare.setCommentId(talkComment.getId());
                nearbyTalkLikeShare.setUid(uid);
                List<NearbyTalkLikeShare> list1 = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
                commentListReply.setIsLike(CollUtil.isNotEmpty(list1));
                commentList.add(commentListReply);
            }
            nearbyTalkDetailReply.setNearbyTalkComments(commentList);

            Userinfo userinfo = userinfoService.selectByUid(talkUid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkDetailReply.setUserinfo(userinfo);

            nearbyTalkDetailReply.setIsLike(false);
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(id);
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkDetailReply.setIsLike(true);

            // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
            Long count = followService.query().eq("user_id", uid).eq("follow_user_id", talkUid).count();
            // 3.判断
            if (count > 0) {
                nearbyTalkDetailReply.setIsFollow(true);
            } else {
                nearbyTalkDetailReply.setIsFollow(false);
            }

            StringBuilder top3 = new StringBuilder();
// 查询前三名奖励记录
            QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                    .eq("talk_id", id).eq("anonymity", 0)
                    .orderByDesc("coin_amount")
                    .last("LIMIT 3");
            List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
// 获取前三名用户的UID列表
            List<Long> uidList = nearbyTalkRewardList.stream()
                    .map(NearbyTalkReward::getUid)
                    .collect(Collectors.toList());

            if (!uidList.isEmpty()) {
                for (Long userId : uidList) {
                    Userinfo userinfoBy = userinfoService.selectByUid(userId);
                    if (userinfo != null) {
                        top3.append(userinfoBy.getNickname()).append("、");
                    }
                }
            } else {
                // 查询前三名点赞记录
                QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                        .eq("talk_id", id)
                        .eq("type", 1)
                        .isNull("comment_id")
                        .orderByAsc("create_time")
                        .last("LIMIT 3");
                List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                // 获取前三名用户的UID列表
                uidList = nearbyTalkLikeShareList.stream()
                        .map(NearbyTalkLikeShare::getUid)
                        .collect(Collectors.toList());

                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                    }
                }
            }
            if (top3.length() > 0) {
                top3.setLength(top3.length() - 1); // Remove the last "、"
            }
            nearbyTalkDetailReply.setTop3(top3.toString());
            return Result.success(nearbyTalkDetailReply);
        } else {
            Long talkUid = byId.getForwardId();
            //说说详情
            NearbyTalkDetailReply nearbyTalkDetailReply = new NearbyTalkDetailReply();
            nearbyTalkDetailReply.setNearbyTalk(byId);
            if (!uid.equals(talkUid)) {
//            浏览量+1
                byId.setPv(byId.getPv() + 1);
                nearbyTalkService.updateById(byId);
            }

            //2、说说回复
            List<NearbyTalkCommentListReply> commentList = Lists.newArrayList();
            NearbyTalkComment nearbyTalkComment = new NearbyTalkComment();
//        根据说说id查说说的评论
            nearbyTalkComment.setTalkId(id);
            List<NearbyTalkComment> list = nearbyTalkCommentService.getList(nearbyTalkComment);
            for (NearbyTalkComment talkComment : list) {
                NearbyTalkCommentListReply commentListReply = new NearbyTalkCommentListReply();
                BeanUtil.copyProperties(talkComment, commentListReply);

                Long uidComment = talkComment.getUid();
                Userinfo userinfo = userinfoService.selectByUid(uidComment);
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                commentListReply.setUserinfo(userinfo);
                //是否已点赞（点赞分享表）
                NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
//
                nearbyTalkLikeShare.setCommentId(talkComment.getId());
                nearbyTalkLikeShare.setUid(uid);
                List<NearbyTalkLikeShare> list1 = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
                commentListReply.setIsLike(CollUtil.isNotEmpty(list1));
                commentList.add(commentListReply);
            }
            nearbyTalkDetailReply.setNearbyTalkComments(commentList);

            Userinfo userinfo = userinfoService.selectByUid(talkUid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkDetailReply.setUserinfo(userinfo);

            nearbyTalkDetailReply.setIsLike(false);
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(id);
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkDetailReply.setIsLike(true);

            // 2.查询是否关注 select count(*) from tb_follow where user_id = ? and follow_user_id = ?
            Long count = followService.query().eq("user_id", uid).eq("follow_user_id", talkUid).count();
            // 3.判断
            if (count > 0) {
                nearbyTalkDetailReply.setIsFollow(true);
            } else {
                nearbyTalkDetailReply.setIsFollow(false);
            }

            StringBuilder top3 = new StringBuilder();
// 查询前三名奖励记录
            QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>()
                    .eq("talk_id", id).eq("anonymity", 0)
                    .orderByDesc("coin_amount")
                    .last("LIMIT 3");
            List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);
// 获取前三名用户的UID列表
            List<Long> uidList = nearbyTalkRewardList.stream()
                    .map(NearbyTalkReward::getUid)
                    .collect(Collectors.toList());

            if (!uidList.isEmpty()) {
                for (Long userId : uidList) {
                    Userinfo userinfoBy = userinfoService.selectByUid(userId);
                    if (userinfo != null) {
                        top3.append(userinfoBy.getNickname()).append("、");
                    }
                }
            } else {
                // 查询前三名点赞记录
                QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                        .eq("talk_id", id)
                        .eq("type", 1)
                        .isNull("comment_id")
                        .orderByAsc("create_time")
                        .last("LIMIT 3");
                List<NearbyTalkLikeShare> nearbyTalkLikeShareList = nearbyTalkLikeShareService.list(nearbyTalkLikeShareQueryWrapper);

                // 获取前三名用户的UID列表
                uidList = nearbyTalkLikeShareList.stream()
                        .map(NearbyTalkLikeShare::getUid)
                        .collect(Collectors.toList());

                if (!uidList.isEmpty()) {
                    for (Long userId : uidList) {
                        Userinfo userinfoBy = userinfoService.selectByUid(userId);
                        if (userinfo != null) {
                            top3.append(userinfoBy.getNickname()).append("、");
                        }
                    }
                }
            }
            if (top3.length() > 0) {
                top3.setLength(top3.length() - 1); // Remove the last "、"
            }
            nearbyTalkDetailReply.setTop3(top3.toString());
            return Result.success(nearbyTalkDetailReply);
        }

    }

    @ApiOperation("消息说说列表")
    @PostMapping("/pageByMsg")
    public Result<List<NearbyTalkListReply>> pageByMsg(@RequestHeader Map<String, String> headers,
                                                       @RequestBody NearbyTalkPageParam param) {
        com.ruoyi.mixun.integration.MixunVisibleTalkPager.validate(param.getPage(), param.getSize());
        Long viewerUid = userService.getUidByToken(getToken(headers));
        if (param.getIdList() != null && param.getIdList().size() > 100) return Result.failure("每次最多请求100个说说ID");
        if (param.getIdList() != null && param.getIdList().stream().anyMatch(id -> id == null || id <= 0)) return Result.failure("说说ID无效");
        List<Long> requestedIds = param.getIdList() == null ? List.of() : new ArrayList<>(new LinkedHashSet<>(param.getIdList()));
        log.info("NearbyTalkApi.pageByMsg param={}", param);
        if (requestedIds.isEmpty()) return Result.success(new ArrayList<>());
        for (Long requested : requestedIds) {
            if (!canViewTalk(nearbyTalkService.getById(requested), viewerUid)) return Result.failure("说说不存在或无权访问");
        }
        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), viewerUid, (p, n) -> nearbyTalkService.getPageByMsg(nearbyTalk, p, n, param.getSortType(), requestedIds, viewerUid));
//        扩展用户信息
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, viewerUid)) continue;
            Userinfo userinfo = userinfoService.selectByUid(talk.getUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            nearbyTalkListReply.setUserinfo(userinfo);
            list.add(nearbyTalkListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("我的说说")
    @PostMapping("/talkListMy")
    public Result<List<NearbyTalkListReply>> talkListMy(@RequestHeader Map<String, String> headers,
                                                        @RequestBody NearbyTalkPageParam param) {

        log.info("NearbyTalkApi.talkListMy param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
        talkQueryWrapper.eq("uid", uid);
        talkQueryWrapper.eq("deleted", 0);
        talkQueryWrapper.like(StringUtils.isNotBlank(param.getContent()), "content", param.getContent());
        talkQueryWrapper.orderByDesc("create_time").orderByDesc("id");
        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.page(new Page<>(p,n), talkQueryWrapper).getRecords());

        Userinfo userinfo = userinfoService.selectByUid(uid);
        if (Objects.nonNull(userinfo)) {
            if (!userinfo.getIcon().startsWith("http"))
                userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
        }
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uid)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            nearbyTalkListReply.setUserinfo(userinfo);

            nearbyTalkListReply.setIsLike(false);
//         点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
            nearbyTalkLikeShare.setType(1);
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkListReply.setIsLike(true);

            Long forwardId = talk.getForwardId();
            if (forwardId != null) {
                NearbyTalk forward = nearbyTalkService.getById(forwardId);
                if (Objects.nonNull(forward)) {
                    nearbyTalkListReply.setForwardContent(forward.getContent());
                    nearbyTalkListReply.setForwardImg(forward.getImg());

                    Userinfo userinfo1 = userinfoService.selectByUid(forward.getUid());
                    String nickname = userinfo1.getNickname();
                    nearbyTalkListReply.setForwardName(nickname);
                }
            }
            list.add(nearbyTalkListReply);
        }
        return Result.success(list);
    }



//    @ApiOperation("我的说说-他人主页")
//    @PostMapping("/talkListByOther")
//    public Result<MyLikeByOtherReply> talkListByOther(@RequestHeader Map<String, String> headers,
//                                                      @RequestBody NearbyTalkOtherHomeParam param) {
//        log.info("NearbyTalkApi.talkListByOther param={}", param);
//        Long uid = userService.getUidByToken(getToken(headers));
//        Long uidBy = param.getUid();
//
//        List<NearbyTalk> page = nearbyTalkService.getPageByUidAndTime(param, uidBy);
//        int size = page.size();
//        Userinfo userinfo = userinfoService.selectByUid(uidBy);
//        if (Objects.nonNull(userinfo)) {
//            if (!userinfo.getIcon().startsWith("http"))
//                userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//        }
//        List<NearbyTalkListReply> list = Lists.newArrayList();
//
//        Iterator<NearbyTalk> iterator = page.iterator();
//        while (iterator.hasNext()) {
//            NearbyTalk record = iterator.next();
//            //  说说是否仅粉丝可见
//            Integer onlyFans = record.getOnlyFans();
////          说说是否仅自己可见
//            Integer onlyOneself = record.getOnlyOneself();
//            String onlyCircle = record.getOnlyCircle();
//            Integer memberLevel = record.getMemberLevel();
//
//            if (Objects.nonNull(onlyOneself) && onlyOneself == 1) {
//                if (record.getOnlyOneself() == 1) {
//                    iterator.remove();
//                    continue;
//                }
//            }
//            if (Objects.nonNull(onlyFans) && onlyFans == 1) {
//                Long talkUid = record.getUid();
//                QueryWrapper<Follow> followQueryWrapper = new QueryWrapper<Follow>().eq("follow_user_id", talkUid).eq("user_id", uidBy);
//                Follow one = followService.getOne(followQueryWrapper);
//                if (Objects.isNull(one)) {
//                    iterator.remove();
//                    continue;
//                }
//            }
//            if (Objects.nonNull(memberLevel)) {
//                QueryWrapper<Userinfo> userinfoQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", uidBy);
//                Userinfo userinfo1 = userinfoService.getOne(userinfoQueryWrapper);
//                if (Objects.nonNull(userinfo1) && userinfo1.getMemberLevel() < memberLevel) {
//                    iterator.remove();
//                    continue;
//                }
//            }
//            String notAnyoneSee = record.getNotAnyoneSee();
//            if (com.ruoyi.mixun.common.utils.StringUtils.isNotBlank(notAnyoneSee)) {
//                String[] split = notAnyoneSee.split(",");
//                boolean contains = Arrays.asList(split).contains(uidBy);
//                if (contains) {
//                    iterator.remove();
//                    continue;
//                }
//            }
//            String anyoneSee = record.getAnyoneSee();
//            if (com.ruoyi.mixun.common.utils.StringUtils.isNotBlank(anyoneSee)) {
//                String[] split = anyoneSee.split(",");
//                boolean contains = Arrays.asList(split).contains(uidBy);
//                if (!contains) {
//                    iterator.remove();
//                    continue;
//                }
//            }
//            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
//            BeanUtil.copyProperties(record, nearbyTalkListReply);
//            nearbyTalkListReply.setUserinfo(userinfo);
//            list.add(nearbyTalkListReply);
//
//        }
//        MyLikeByOtherReply myLikeByOtherReply = new MyLikeByOtherReply();
//        myLikeByOtherReply.setNearbyTalkListReplies(list);
//        if (size > 0) {
//            myLikeByOtherReply.setIsPage(true);
//        } else {
//            myLikeByOtherReply.setIsPage(false);
//        }
//
//
//        return Result.success(myLikeByOtherReply);
//    }

    @ApiOperation("我的说说-他人主页")
    @PostMapping("/talkListByOther")
    public Result<MyLikeByOtherReply> talkListByOther(@RequestHeader Map<String, String> headers,
                                                      @RequestBody NearbyTalkOtherHomeParam param) {
        log.info("NearbyTalkApi.talkListByOther param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long uidBy = param.getUid();
        Integer type = param.getType();
        if (Objects.isNull(type)){
            type= 0;
        }

        Userinfo userinfoBy = userinfoService.selectByUid(uidBy);
        if (Objects.nonNull(userinfoBy)) {
            if (!userinfoBy.getIcon().startsWith("http"))
                userinfoBy.setIcon(ossProperties.getImgDomain() + userinfoBy.getIcon());
        }
        int size =0;
        List<NearbyTalk> page = new ArrayList<>();
        if (type == 0){
            page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.getPageByUidAndTime(candidatePage(param, p, n, NearbyTalkOtherHomeParam.class), uidBy));
            size = page.size();
        }else if (type == 1){
            page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.getPageByTalkType(candidatePage(param, p, n, NearbyTalkOtherHomeParam.class), uidBy, param.getType()));
            size = page.size();
        }else if (type == 2){
            page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.getPageByTalkType(candidatePage(param, p, n, NearbyTalkOtherHomeParam.class), uidBy, param.getType()));
            size = page.size();
        }
        List<NearbyTalkListReply> replyList = Lists.newArrayList();
        if (!Objects.equals(uidBy, uid)){
            Iterator<NearbyTalk> iterator = page.iterator();
            while (iterator.hasNext()) {
                NearbyTalk record = iterator.next();
                if (!canViewTalk(record, uid)) { iterator.remove(); continue; }
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
                BeanUtil.copyProperties(record, nearbyTalkListReply);
                nearbyTalkListReply.setUserinfo(userinfoBy);
                replyList.add(nearbyTalkListReply);
            }
            MyLikeByOtherReply myLikeByOtherReply = new MyLikeByOtherReply();
            myLikeByOtherReply.setNearbyTalkListReplies(replyList);
            if (size > 0) {
                myLikeByOtherReply.setIsPage(true);
            } else {
                myLikeByOtherReply.setIsPage(false);
            }
            return Result.success(myLikeByOtherReply);
        }else {
            //是自己直接返回
            for (NearbyTalk talk : page) {
                if (!canViewTalk(talk, uid)) continue;
                NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
                BeanUtil.copyProperties(talk, nearbyTalkListReply);
                nearbyTalkListReply.setUserinfo(userinfoBy);
                replyList.add(nearbyTalkListReply);
            }
            MyLikeByOtherReply myLikeByOtherReply = new MyLikeByOtherReply();
            myLikeByOtherReply.setNearbyTalkListReplies(replyList);
            if (size > 0) {
                myLikeByOtherReply.setIsPage(true);
            } else {
                myLikeByOtherReply.setIsPage(false);
            }
            return Result.success(myLikeByOtherReply);
        }


    }


    @ApiOperation("说说-我的喜欢")
    @PostMapping("/talkListMyLike")
    public Result<List<NearbyTalkListReply>> talkListMyLike(@RequestHeader Map<String, String> headers,
                                                            @RequestBody NearbyTalkPageParam param) {
        log.info("NearbyTalkApi.talkListMyLike param={}", param);
        log.info("NearbyTalkApi.talkListMyLike page={}", param.getPage());
        log.info("NearbyTalkApi.talkListMyLike size={}", param.getSize());
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", uid);
        UserPrivacySettings settings = userPrivacySettingsService.getOne(settingsQueryWrapper);
        Integer turnOffLikes = settings.getTurnOffLikes();
        if (Objects.nonNull(turnOffLikes) && turnOffLikes == 1) {
            return Result.failure("我的喜欢隐私设置已开启");
        }

        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
        nearbyTalk.setUid(uid);
        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.talkListMyLike(nearbyTalk, p, n, param.getSortType()));

        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uid)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            Userinfo userinfo = userinfoService.selectByUid(talk.getUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            list.add(nearbyTalkListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("说说-我的喜欢-他人主页")
    @PostMapping("/talkListMyLikeByOther")
    public Result<MyLikeByOtherReply> talkListMyLikeByOther(@RequestHeader Map<String, String> headers,
                                                            @RequestBody NearbyTalkPageParam param) {
        log.info("NearbyTalkApi.talkListMyLikeByOther param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long uidBy = param.getUid();

        NearbyTalk nearbyTalk = new NearbyTalk();
        BeanUtil.copyProperties(param, nearbyTalk);
        nearbyTalk.setUid(uidBy);
        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.talkListMyLike(nearbyTalk, p, n, param.getSortType()));
        int size = page.size();
        List<NearbyTalkListReply> list = Lists.newArrayList();
//        for (NearbyTalk talk : page) {
//            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
//            BeanUtil.copyProperties(talk, nearbyTalkListReply);
//            nearbyTalkListReply.setUserinfo(userinfo);
//            list.add(nearbyTalkListReply);
//        }
        Iterator<NearbyTalk> iterator = page.iterator();
        while (iterator.hasNext()) {
            NearbyTalk record = iterator.next();
            if (!canViewTalk(record, uid)) { iterator.remove(); continue; }
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(record, nearbyTalkListReply);
            Userinfo userinfo = userinfoService.selectByUid(record.getUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);

            list.add(nearbyTalkListReply);

        }
        MyLikeByOtherReply myLikeByOtherReply = new MyLikeByOtherReply();
        myLikeByOtherReply.setNearbyTalkListReplies(list);
        if (size > 0) {
            myLikeByOtherReply.setIsPage(true);
        } else {
            myLikeByOtherReply.setIsPage(false);
        }


        return Result.success(myLikeByOtherReply);
    }


//    @ApiOperation("说说删除")
//    @PostMapping("/del")
//    public Result<Void> del(@RequestHeader Map<String, String> headers,
//                            @RequestBody @Valid NearbyTalkParam param) {
//        log.info("NearbyTalkApi.del param={}", param);
//        Long uid = userService.getUidByToken(getToken(headers));
////
//        LambdaQueryWrapper<NearbyTalk> queryWrapper = Wrappers.lambdaQuery();
//        queryWrapper.eq(NearbyTalk::getId, param.getId());
//        queryWrapper.eq(NearbyTalk::getUid, uid);
//        // 拿到经纬度
//        Double longitude1 = param.getLongitude();
//        Double latitude1 = param.getLatitude();
//        if (Objects.nonNull(longitude1)) {
//            NearbyTalk one = nearbyTalkService.getOne(queryWrapper);
//            Double longitude = one.getLongitude();
//            Double latitude = one.getLatitude();
//            //计算距离
//            double distance = MapUtil.getDistance(latitude1, longitude1, latitude, longitude);
//            if (distance >= 1000) {
//                return Result.failure("您当前不在说说发表范围一千米内，不可删除");
//            }
//        }
//
//        nearbyTalkService.remove(queryWrapper);
//        return Result.success();
//    }

    @ApiOperation("说说点赞列表")
    @PostMapping("/myNearbyTalkLikeList")
    public Result<List<NearbyTalkLikeShareReply>> myNearbyTalkLikeList(@RequestHeader Map<String, String> headers,
                                                                       @RequestBody IdPageParam param) {
        log.info("NearbyTalkApi.myNearbyTalkLikeList param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getId()), uid)) return Result.failure("说说不存在或无权访问");
        Long talkId = param.getId();
        String name = param.getName();
        if (StringUtils.isNotBlank(name)) {
            List<NearbyTalkLikeShareReply> nearbyTalkLikeShareReplyList = nearbyTalkLikeShareService.searchName(talkId, name);
            return Result.success(nearbyTalkLikeShareReplyList);
        }else {
            LambdaQueryWrapper<NearbyTalkLikeShare> likeShareLambdaQueryWrapper
                    = new LambdaQueryWrapper<NearbyTalkLikeShare>().eq(NearbyTalkLikeShare::getTalkId, talkId);
            List<NearbyTalkLikeShare> records = nearbyTalkLikeShareService
                    .page(new Page<>(param.getPage(), param.getSize()), likeShareLambdaQueryWrapper).getRecords();

            List<NearbyTalkLikeShareReply> replyList = new ArrayList<>();
            for (NearbyTalkLikeShare record : records) {
                NearbyTalkLikeShareReply nearbyTalkLikeShareReply = new NearbyTalkLikeShareReply();
                BeanUtil.copyProperties(record, nearbyTalkLikeShareReply);

                Long uidBy = record.getUid();
                AdminUserInfoDto userinfo = userinfoService.selectNameIconById(uidBy);
                nearbyTalkLikeShareReply.setUserinfo(userinfo);

                replyList.add(nearbyTalkLikeShareReply);
            }
            return Result.success(replyList);
        }

    }


    @ApiOperation("说说删除")
    @PostMapping("/del")
    public Result<Void> del(@RequestHeader Map<String, String> headers,
                              @RequestBody @Valid NearbyTalkParam param) throws InterruptedException {
        log.info("NearbyTalkApi.delV2 param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        LambdaQueryWrapper<NearbyTalk> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(NearbyTalk::getId, param.getId());
        queryWrapper.eq(NearbyTalk::getUid, uid);
        NearbyTalk one = nearbyTalkService.getOne(queryWrapper);
        if (Objects.isNull(one)) {
            return Result.failure("说说不存在");
        }

        List<Long> uids = param.getUids();
        //判断集合是否为空
        if (CollectionUtils.isNotEmpty(uids)) {
            int size = uids.size();
            //扣除密币
            // 原来点赞逻辑
            Integer aggregated = userWalletBalanceService.aggregatePayment(uid, size, "说说删除消耗", 11);
            if (aggregated > 0) {
                for (Long uidBy : uids) {
                    LambdaQueryWrapper<NearbyTalkLikeShare> likeShareLambdaQueryWrapper = Wrappers.lambdaQuery(NearbyTalkLikeShare.class);
                    likeShareLambdaQueryWrapper.eq(NearbyTalkLikeShare::getTalkId, param.getId());
                    likeShareLambdaQueryWrapper.eq(NearbyTalkLikeShare::getUid, uidBy);
                    boolean remove = nearbyTalkLikeShareService.remove(likeShareLambdaQueryWrapper);
                    if (!remove) {
                        return Result.failure("删除失败");
                    }
                }
            }else {
                return Result.failure("账户余额不足");
            }
        }
        // 拿到经纬度
        Double longitude1 = param.getLongitude();
        Double latitude1 = param.getLatitude();

        Double longitude = one.getLongitude();
        Double latitude = one.getLatitude();
        if (longitude != 0 ) {
            //计算距离
            double distance = MapUtil.getDistance(latitude1, longitude1, latitude, longitude);
            if (distance >= 1000) {
                return Result.failure("您当前不在说说发表范围一千米内，不可删除");
            }
        }

        UpdateWrapper<NearbyTalk> updateWrapper = new UpdateWrapper<NearbyTalk>().eq("id", param.getId())
                .set("deleted", 1);
        boolean update = nearbyTalkService.update(updateWrapper);
        if (!update) {
            return Result.failure("删除失败");
        }
        return Result.success();

        //删除转发的说说(关联的信息)
//        LambdaQueryWrapper<NearbyTalk> queryWrapperDel = Wrappers.lambdaQuery();
//        queryWrapperDel.eq(NearbyTalk::getForwardId, param.getId());
//        nearbyTalkService.remove(queryWrapperDel);
//        if (Objects.nonNull(one.getForwardId())) {
//            one.setForwardId(null);
//            nearbyTalkService.updateById(one);
//        }
        //说说打赏密币数
//        int result = nearbyTalkRewardService.getSumOfCoinAmount(param.getId());
//        if (result > 10) {
//            return Result.failure("该说说已获得10密币以上打赏，不可删除");
//        }
//
//        //判断点赞和打赏
//        if (one.getLikeNum() > 5) {
//            one.setDeleted(1);
//            nearbyTalkService.updateById(one);
//        } else {
//            nearbyTalkService.remove(queryWrapper);
//        }
//        //删除说说评论
//        QueryWrapper<NearbyTalkComment> nearbyTalkCommentQueryWrapper = new QueryWrapper<NearbyTalkComment>().eq("talk_id", param.getId());
//        nearbyTalkCommentService.remove(nearbyTalkCommentQueryWrapper);
//        //删除说说点赞
//        QueryWrapper<NearbyTalkLikeShare> nearbyTalkLikeShareQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>().eq("talk_id", param.getId());
//        nearbyTalkLikeShareService.remove(nearbyTalkLikeShareQueryWrapper);
//        //删除说说打赏
////        QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("talk_id", param.getId());
//        //删除消息（点赞评论消息、打赏消息）
//        QueryWrapper<NearbyTalkMsg> talkMsgQueryWrapper = new QueryWrapper<NearbyTalkMsg>().eq("talk_id", param.getId());
//        nearbyTalkMsgService.remove(talkMsgQueryWrapper);
//        nearbyTalkRewardService.remove(new QueryWrapper<NearbyTalkReward>().eq("talk_id", param.getId()));
    }


    @ApiOperation("评论删除")
    @PostMapping("/commentDel")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> commentDel(@RequestHeader Map<String, String> headers,
                                   @RequestBody @Valid NearbyTalkCommentDelParam param) {
        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalkComment comment = nearbyTalkCommentService.getOne(new QueryWrapper<NearbyTalkComment>()
                .eq("id", param.getId()).eq("uid", uid).last("FOR UPDATE"));
        if (comment == null) return Result.failure("评论不存在或无权删除");
        NearbyTalk talk = nearbyTalkService.getOne(new QueryWrapper<NearbyTalk>().eq("id", comment.getTalkId()).last("FOR UPDATE"));
        if (talk == null) throw new com.ruoyi.mixun.exception.CustomException("关联说说不存在，删除未完成");
        QueryWrapper<NearbyTalkComment> owned = new QueryWrapper<NearbyTalkComment>().eq("id", param.getId()).eq("uid", uid);
        if (!nearbyTalkCommentService.remove(owned)) return Result.failure("评论删除失败");
        if (talk.getCommentNum() == null || talk.getCommentNum() <= 0) throw new com.ruoyi.mixun.exception.CustomException("评论计数不一致，删除未完成");
        UpdateWrapper<NearbyTalk> count = new UpdateWrapper<NearbyTalk>().eq("id", talk.getId())
                .setSql("comment_num = comment_num - 1");
        if (!nearbyTalkService.update(count)) throw new com.ruoyi.mixun.exception.CustomException("评论计数更新失败");
        QueryWrapper<NearbyTalkMsg> notifications = new QueryWrapper<NearbyTalkMsg>().eq("comment_id", param.getId()).eq("talk_id", talk.getId());
        if (nearbyTalkMsgService.count(notifications) > 0 && !nearbyTalkMsgService.remove(notifications))
            throw new com.ruoyi.mixun.exception.CustomException("评论通知删除失败");
        afterPublishingCommit(() -> redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP).clear());
        return Result.success();
    }

    @ApiOperation("说说发起评论~")
    @PostMapping("/comment")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> comment(@RequestHeader Map<String, String> headers,
                                @RequestBody @Valid NearbyTalkCommentParam param) {
        Long visibilityViewer = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getTalkId()), visibilityViewer)) return Result.failure("说说不存在或无权访问");
        if (param.getCommentId() != null && param.getCommentId() != 0) {
            NearbyTalkComment quoted = nearbyTalkCommentService.getById(param.getCommentId());
            if (quoted == null || !param.getTalkId().equals(quoted.getTalkId())) return Result.failure("引用评论不属于该说说");
        }

        log.info("NearbyTalkApi.comment param={}", param);
        String content = param.getCommentContent();
        String rejection = publishingPolicy.rejectionReason(content, null);
        if (rejection != null) return Result.failure(rejection);

        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalk lockedTalk = nearbyTalkService.getOne(new QueryWrapper<NearbyTalk>().eq("id", param.getTalkId()).last("FOR UPDATE"));
        if (!canViewTalk(lockedTalk, uid)) return Result.failure("说说不存在或无权访问");
        // 说说评论表 1点赞 2评论
        NearbyTalkComment nearbyTalkCommentSave = new NearbyTalkComment();
        BeanUtil.copyProperties(param, nearbyTalkCommentSave);
        nearbyTalkCommentSave.setUid(uid);
        nearbyTalkCommentSave.setType(2);
        boolean save = nearbyTalkCommentService.save(nearbyTalkCommentSave);
        if (!save) throw new com.ruoyi.mixun.exception.CustomException("评论保存失败");
        if (save) {
            RMap<String, List<NearbyTalkListReply>> map = redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
            afterPublishingCommit(map::clear);
//            说说表评论数加1
            NearbyTalk byId = lockedTalk;
            byId.setCommentNum(byId.getCommentNum() + 1);
            boolean b = nearbyTalkService.updateById(byId);
            if (!b) throw new com.ruoyi.mixun.exception.CustomException("评论计数更新失败");
            if (b) {
//                查说说的Uid
                Long msgUid;
                if (Objects.nonNull(param.getCommentId()) && param.getCommentId() != 0) {
                    //评论 说说的评论
                    NearbyTalkComment talkComment = nearbyTalkCommentService.getById(param.getCommentId());
                    msgUid = talkComment.getUid();//评论是谁的
                    //todo 这里不记录评论的评论数了

                } else {
                    //评论说说
                    msgUid = byId.getUid();
                }
//                说说关联表
                NearbyTalkMsg msg = new NearbyTalkMsg();
                msg.setUid(msgUid);//谁的消息
                msg.setRelatedUid(uid);//谁发起的
                msg.setTalkId(byId.getId());
                msg.setCommentId(nearbyTalkCommentSave.getId());
                msg.setMsgType(2);
                msg.setUnreadNum(1);
                msg.setStatus(0);
                if (!nearbyTalkMsgService.save(msg)) throw new com.ruoyi.mixun.exception.CustomException("评论通知保存失败");

            }
        }
        return publishingPolicy.success();
    }


    @ApiOperation("点赞 说说的评论")
    @PostMapping("/likeComment")
    public Result<Void> likeComment(@RequestHeader Map<String, String> headers,
                                    @RequestBody @Valid NearbyTalkLikeCommentParam param) {
        Long visibilityViewer = userService.getUidByToken(getToken(headers));
        NearbyTalkComment targetComment = nearbyTalkCommentService.getById(param.getCommentId());
        if (targetComment == null || !canViewTalk(nearbyTalkService.getById(targetComment.getTalkId()), visibilityViewer)) return Result.failure("说说不存在或无权访问");

        log.info("NearbyTalkApi.likeComment param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uid = userService.getUidByToken(getToken(headers));

        Long commentId = param.getCommentId();
        Integer type = param.getType();

        if (type.equals(1)) {
            //点赞
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            BeanUtil.copyProperties(param, nearbyTalkLikeShare);
            nearbyTalkLikeShare.setUid(uid);
            List<NearbyTalkLikeShare> list = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(list)) {
                return Result.failure("已点赞");
            }
            boolean save = nearbyTalkLikeShareService.save(nearbyTalkLikeShare);
            if (save) {
                //更新评论总点赞数
                NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                byId.setLikeNum(byId.getLikeNum() + 1);
                byId.setType(1);
                boolean b = nearbyTalkCommentService.updateById(byId);
                if (b && !byId.getUid().equals(uid)) {
                    NearbyTalkMsg msg = new NearbyTalkMsg();
                    msg.setUid(byId.getUid());//谁的消息
                    msg.setRelatedUid(uid);//谁发起的
                    msg.setTalkId(byId.getTalkId());
                    msg.setCommentId(commentId);
                    msg.setMsgType(1);
                    msg.setUnreadNum(1);
                    msg.setStatus(0);
                    nearbyTalkMsgService.save(msg);
                    RMap<String, List<NearbyTalkListReply>> map = redissonClient.getMap(RedisKeys.NEARBY_TALK_PAGE_MAP);
                    map.clear();
                }
            }
            eventTrackLogService.insert(uid, "nearby_talk_page", EventTypeEnum.agree_key, commonParam);
        } else if (type.equals(2)) {
            //分享评论
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            BeanUtil.copyProperties(param, nearbyTalkLikeShare);
            nearbyTalkLikeShare.setUid(uid);
            boolean save = nearbyTalkLikeShareService.save(nearbyTalkLikeShare);
            if (save) {
                //todo 增加评论的评论数

            }
        } else {
            //取消点赞
            LambdaQueryWrapper<NearbyTalkLikeShare> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.eq(NearbyTalkLikeShare::getCommentId, commentId);
            queryWrapper.eq(NearbyTalkLikeShare::getUid, uid);
            queryWrapper.eq(NearbyTalkLikeShare::getType, 1);
            boolean remove = nearbyTalkLikeShareService.remove(queryWrapper);
            if (remove) {
                //更新评论总点赞数
                NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                byId.setLikeNum(byId.getLikeNum() - 1);
                boolean b = nearbyTalkCommentService.updateById(byId);
                if (b) {
                    LambdaQueryWrapper<NearbyTalkMsg> wrapper = Wrappers.lambdaQuery();
                    wrapper.eq(NearbyTalkMsg::getCommentId, param.getCommentId());
                    wrapper.eq(NearbyTalkMsg::getRelatedUid, uid);
                    wrapper.eq(NearbyTalkMsg::getMsgType, 1);
                    wrapper.eq(NearbyTalkMsg::getStatus, 0);
                    nearbyTalkMsgService.remove(wrapper);
                }
            }
        }
        return Result.success();
    }

    @ApiOperation("点赞、分享说说~")
    @PostMapping("/likeShare")
    @com.ruoyi.mixun.integration.MixunTransactional
    public Result<Void> likeShare(@RequestHeader Map<String, String> headers,
                                  @RequestBody @Valid NearbyTalkLikeShareParam param) throws InterruptedException {
        Long uid = userService.getUidByToken(getToken(headers));
        Integer type = param.getType();
        if (uid == null || param.getTalkId() == null || param.getTalkId() <= 0
                || type == null || type < 1 || type > 3) return Result.failure("点赞操作参数无效");
        NearbyTalk snapshot = nearbyTalkService.getById(param.getTalkId());
        Map<Long, NearbyTalk> snapshots = new TreeMap<>();
        NearbyTalk cursor = snapshot;
        while (cursor != null) {
            if (snapshots.size() >= 100) return Result.failure("转发层级过多，无法点赞");
            if (!talkVisibility.canView(cursor, uid) || snapshots.putIfAbsent(cursor.getId(), cursor) != null)
                return Result.failure("说说不存在或无权访问");
            if (cursor.getForwardId() == null) break;
            cursor = nearbyTalkService.getById(cursor.getForwardId());
        }
        if (cursor == null) return Result.failure("说说不存在或无权访问");
        NearbyTalk source = snapshot.getForwardId() == null ? null : snapshots.get(snapshot.getForwardId());
        boolean paid = type == 1 && !uid.equals(snapshot.getUid());
        // 先按 UID 锁全部资金参与者，再按 ID 锁说说；不在持有说说锁时逆序请求钱包锁。
        Map<Long, UserWalletBalance> wallets = new TreeMap<>();
        if (paid) {
            Set<Long> participants = new TreeSet<>();
            participants.add(uid); participants.add(snapshot.getUid());
            if (snapshot.getForwardId() != null) {
                if (source == null || source.getUid() == null) return Result.failure("转发来源不存在");
                participants.add(source.getUid());
            }
            for (Long participant : participants) {
                UserWalletBalance wallet = userWalletBalanceService.getOne(
                        new QueryWrapper<UserWalletBalance>().eq("uid", participant).last("FOR UPDATE"));
                if (wallet == null) throw new IllegalStateException("点赞参与者钱包不存在");
                wallets.put(participant, wallet);
            }
        }
        Map<Long, NearbyTalk> locked = new TreeMap<>();
        for (Long id : snapshots.keySet()) locked.put(id, nearbyTalkService.getOne(
                new QueryWrapper<NearbyTalk>().eq("id", id).last("FOR UPDATE")));
        for (Long id : snapshots.keySet()) {
            NearbyTalk current = locked.get(id);
            if (!sameLikeTarget(snapshots.get(id), current)) throw new IllegalStateException("说说已变更，请重试");
            // 必须使用锁内当前行；普通查询在 RR 或 MyBatis 缓存下可能仍是旧可见性。
            if (!talkVisibility.canView(current, uid)) return Result.failure("说说不存在或无权访问");
        }
        NearbyTalk talk = locked.get(snapshot.getId());
        QueryWrapper<NearbyTalkLikeShare> liked = new QueryWrapper<NearbyTalkLikeShare>()
                .eq("talk_id", talk.getId()).eq("uid", uid).eq("type", 1).last("FOR UPDATE");
        boolean exists = !nearbyTalkLikeShareService.list(liked).isEmpty();
        if (type == 1) {
            if (exists) return Result.failure("已点赞");
            if (paid && !Integer.valueOf(1).equals(userWalletBalanceService.aggregatePayment(uid, 1, "点赞消耗", 5)))
                return Result.failure("余额不足");
            NearbyTalkLikeShare like = new NearbyTalkLikeShare();
            like.setTalkId(talk.getId()); like.setUid(uid); like.setType(1);
            requireLikeWrite(nearbyTalkLikeShareService.save(like), "点赞记录保存失败");
            requireLikeWrite(nearbyTalkService.update(new UpdateWrapper<NearbyTalk>().eq("id", talk.getId())
                    .setSql("like_num = COALESCE(like_num, 0) + 1")), "点赞计数更新失败");
            if (paid) {
                NearbyTalkMsg notice = new NearbyTalkMsg();
                notice.setUid(talk.getUid()); notice.setRelatedUid(uid); notice.setTalkId(talk.getId());
                notice.setCommentId(0L); notice.setMsgType(1); notice.setUnreadNum(1); notice.setStatus(0);
                requireLikeWrite(nearbyTalkMsgService.save(notice), "点赞通知保存失败");
                if (source == null) creditLikeIncome(wallets.get(talk.getUid()), new BigDecimal("0.05"), talk.getId(), "点赞收益");
                else {
                    creditLikeIncome(wallets.get(talk.getUid()), new BigDecimal("0.01"), talk.getId(), "转发说说点赞收益");
                    creditLikeIncome(wallets.get(source.getUid()), new BigDecimal("0.04"), talk.getId(), "转发来源说说点赞收益");
                }
            }
        } else if (type == 2) {
            NearbyTalkLikeShare share = new NearbyTalkLikeShare();
            share.setTalkId(talk.getId()); share.setUid(uid); share.setType(2);
            requireLikeWrite(nearbyTalkLikeShareService.save(share), "分享记录保存失败");
            requireLikeWrite(nearbyTalkService.update(new UpdateWrapper<NearbyTalk>().eq("id", talk.getId())
                    .setSql("share_num = COALESCE(share_num, 0) + 1")), "分享计数更新失败");
        } else {
            if (!exists) return Result.failure("尚未点赞");
            requireLikeWrite(nearbyTalkLikeShareService.remove(new QueryWrapper<NearbyTalkLikeShare>()
                    .eq("talk_id", talk.getId()).eq("uid", uid).eq("type", 1)), "取消点赞失败");
            requireLikeWrite(nearbyTalkService.update(new UpdateWrapper<NearbyTalk>().eq("id", talk.getId())
                    .setSql("like_num = GREATEST(COALESCE(like_num, 0) - 1, 0)")), "取消点赞计数更新失败");
            QueryWrapper<NearbyTalkMsg> notice = new QueryWrapper<NearbyTalkMsg>()
                    .eq("talk_id", talk.getId()).eq("related_uid", uid).eq("msg_type", 1);
            if (nearbyTalkMsgService.count(notice) > 0)
                requireLikeWrite(nearbyTalkMsgService.remove(notice), "取消点赞通知更新失败");
            // 沿用原规则：取消仅移除赞，不退款、不追回已产生收益。
        }
        return Result.success();
    }

    private boolean sameLikeTarget(NearbyTalk before, NearbyTalk current) {
        return current != null && Objects.equals(before.getUid(), current.getUid())
                && Objects.equals(before.getForwardId(), current.getForwardId());
    }

    private void requireLikeWrite(boolean written, String message) {
        if (!written) throw new IllegalStateException(message);
    }

    private void creditLikeIncome(UserWalletBalance wallet, BigDecimal amount, Long talkId, String description) {
        BigDecimal before = wallet.getSecretMoney() == null ? BigDecimal.ZERO : wallet.getSecretMoney();
        BigDecimal after = before.add(amount);
        // 仅写密宝字段，避免付款人同时为源作者时将已扣积分覆盖回旧值。
        requireLikeWrite(userWalletBalanceService.update(new UpdateWrapper<UserWalletBalance>()
                .eq("uid", wallet.getUid()).set("secret_money", after)), "点赞收益入账失败");
        wallet.setSecretMoney(after);
        UserWalletLog income = new UserWalletLog(); income.setUid(wallet.getUid()); income.setRelatedId(talkId);
        income.setLogType(2); income.setDetailType(3); income.setDetailDesc(description);
        income.setSecretMoney(amount); income.setCreateAt(LocalDateTime.now());
        requireLikeWrite(walletLogDao.save(income), "点赞收益流水保存失败");
    }


//    @ApiOperation("说说详情")
//    @PostMapping("/detail")
//    public Result<NearbyTalkDetailReply> detail(@RequestHeader Map<String, String> headers,
//                                                @RequestBody @Valid NearbyTalkParam param) {
//        log.info("NearbyTalkApi.detail param={}", param);
//        Long uid = userService.getUidByToken(getToken(headers));
////        1、根据id查询说说
//        NearbyTalk byId = nearbyTalkService.getById(param.getId());
//        if (Objects.isNull(byId)) {
//            return Result.failure("说说不存在");
//        }
//        //说说详情
//        NearbyTalkDetailReply nearbyTalkDetailReply = new NearbyTalkDetailReply();
//        nearbyTalkDetailReply.setNearbyTalk(byId);
//        if (!uid.equals(byId.getUid())) {
////            浏览量+1
//            byId.setPv(byId.getPv() + 1);
//            nearbyTalkService.updateById(byId);
//        }
//
//        //2、说说回复
//        List<NearbyTalkCommentListReply> commentList = Lists.newArrayList();
//        NearbyTalkComment nearbyTalkComment = new NearbyTalkComment();
////        根据说说id查说说的评论
//        nearbyTalkComment.setTalkId(param.getId());
//        List<NearbyTalkComment> list = nearbyTalkCommentService.getList(nearbyTalkComment);
//        for (NearbyTalkComment talkComment : list) {
//            NearbyTalkCommentListReply commentListReply = new NearbyTalkCommentListReply();
//            BeanUtil.copyProperties(talkComment, commentListReply);
//
//            Long uidComment = talkComment.getUid();
//            Userinfo userinfo = userinfoService.selectByUid(uidComment);
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            commentListReply.setUserinfo(userinfo);
//            //是否已点赞（点赞分享表）
//            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
////
//            nearbyTalkLikeShare.setCommentId(talkComment.getId());
//            nearbyTalkLikeShare.setUid(uid);
//            List<NearbyTalkLikeShare> list1 = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
//            commentListReply.setIsLike(CollUtil.isNotEmpty(list1));
//            commentList.add(commentListReply);
//        }
//        nearbyTalkDetailReply.setNearbyTalkComments(commentList);
//
//        Userinfo userinfo = userinfoService.selectByUid(byId.getUid());
//        if (Objects.nonNull(userinfo)) {
//            if (!userinfo.getIcon().startsWith("http"))
//                userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//        }
//        nearbyTalkDetailReply.setUserinfo(userinfo);
//
//        nearbyTalkDetailReply.setIsLike(false);
//        NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
//        nearbyTalkLikeShare.setTalkId(param.getId());
//        nearbyTalkLikeShare.setUid(uid);
//        nearbyTalkLikeShare.setType(1);
//        List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
//        if (CollUtil.isNotEmpty(likeShareList)) nearbyTalkDetailReply.setIsLike(true);
//        return Result.success(nearbyTalkDetailReply);
//    }
//


    @ApiOperation("按评论点赞查询消息数")
    @PostMapping("/unreadNumLikeComment")
    public Result<NearbyTalkUnreadNumReply> unreadNumLikeComment(@RequestHeader Map<String, String> headers, @RequestBody NearbyTalkMsgPageParam param) {
        log.info("NearbyTalkApi.unreadNumLikeComment");
        Long uid = userService.getUidByToken(getToken(headers));

        NearbyTalkMsg nearbyTalkMsg = new NearbyTalkMsg();
        nearbyTalkMsg.setUid(uid);
        nearbyTalkMsg.setMsgType(param.getMsgType());
//        是否已读 1是0否
        nearbyTalkMsg.setStatus(param.getStatus());
        List<NearbyTalkMsg> list = nearbyTalkMsgService.getList(nearbyTalkMsg);
        Long unreadNum = 0l;
        List<Long> nearbyIdList = Lists.newArrayList();
        for (NearbyTalkMsg talk : list) {
            unreadNum += talk.getUnreadNum();
            nearbyIdList.add(talk.getId());
        }
        NearbyTalkUnreadNumReply nearbyTalkUnreadNumReply = new NearbyTalkUnreadNumReply();
        nearbyTalkUnreadNumReply.setUnreadNum(unreadNum);
        nearbyTalkUnreadNumReply.setNearbyIdList(nearbyIdList);
        return Result.success(nearbyTalkUnreadNumReply);
    }

    @ApiOperation("未读消息数")
    @PostMapping("/unreadNum")
    public Result<NearbyTalkUnreadNumReply> unreadNum(@RequestHeader Map<String, String> headers) {
        log.info("NearbyTalkApi.unreadNum");
        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalkMsg nearbyTalkMsg = new NearbyTalkMsg();
        nearbyTalkMsg.setUid(uid);
        nearbyTalkMsg.setStatus(0);
        List<NearbyTalkMsg> list = nearbyTalkMsgService.getList(nearbyTalkMsg);
        Long unreadNum = 0l;
        List<Long> nearbyIdList = Lists.newArrayList();
        for (NearbyTalkMsg talk : list) {
            unreadNum += talk.getUnreadNum();
            nearbyIdList.add(talk.getId());
        }
        NearbyTalkUnreadNumReply nearbyTalkUnreadNumReply = new NearbyTalkUnreadNumReply();
        nearbyTalkUnreadNumReply.setUnreadNum(unreadNum);
        nearbyTalkUnreadNumReply.setNearbyIdList(nearbyIdList);
        return Result.success(nearbyTalkUnreadNumReply);
    }


//    @ApiOperation("未读消息列表")
//    @PostMapping("/unreadMsgPage")
//    public Result<List<NearbyTalkMsgListReply>> unreadMsgPage(@RequestHeader Map<String, String> headers,
//                                                              @RequestBody NearbyTalkMsgPageParam param) {
//        log.info("NearbyTalkApi.unreadMsgPage param：{}", param);
//        Long uid = userService.getUidByToken(getToken(headers));
//        NearbyTalkMsg nearbyTalkMsg = new NearbyTalkMsg();
//        nearbyTalkMsg.setUid(uid);
//        nearbyTalkMsg.setStatus(param.getStatus());
//        nearbyTalkMsg.setMsgType(param.getMsgType());
//        List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(param.getPage(), param.getSize(), (p,n) -> nearbyTalkMsgService.getPageByMsg(nearbyTalkMsg,p,n,param.getIdList()), NearbyTalkMsg::getId, msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));
//        List<NearbyTalkMsgListReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
//        for (NearbyTalkMsg talk : list) {
//            NearbyTalkMsgListReply nearbyTalkUnreadNumReply = new NearbyTalkMsgListReply();
//            BeanUtil.copyProperties(talk, nearbyTalkUnreadNumReply);
//
//            Integer msgType = talk.getMsgType();
//            if(msgType == 2){
//                Long commentId = talk.getCommentId();
//                NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
//                nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
//            }
//            Long talkId = talk.getTalkId();
//            NearbyTalk byId = nearbyTalkService.getById(talkId);
//            if(Objects.nonNull(byId)){
//                nearbyTalkUnreadNumReply.setTalkContent(byId.getContent());
//                nearbyTalkUnreadNumReply.setImg(byId.getImg());
//            }
//
//            Long relatedUid = talk.getRelatedUid();
//            Userinfo userinfo = userinfoService.selectByUid(relatedUid);
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            nearbyTalkUnreadNumReply.setUserinfo(userinfo);
//            nearbyTalkMsgListReplyList.add(nearbyTalkUnreadNumReply);
//        }
//
//        return Result.success(nearbyTalkMsgListReplyList);
//    }


    @ApiOperation("我的点赞评论消息列表")
    @PostMapping("/unreadMsgPageV2")
    public Result<List<NearbyTalkMsgListReply>> unreadMsgPageV2(@RequestHeader Map<String, String> headers,
                                                                @RequestBody NearbyTalkMsgPageParam param) {
        log.info("NearbyTalkApi.unreadMsgPageV2 param：{}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        log.info("NearbyTalkApi.unreadMsgPageV2 uid：{}", uid);
        NearbyTalkMsg nearbyTalkMsg = new NearbyTalkMsg();
//        nearbyTalkMsg.setUid(uid);
//        nearbyTalkMsg.setStatus(param.getStatus());
        nearbyTalkMsg.setMsgType(param.getMsgType());

        Integer page = param.getPage();
        Integer size = param.getSize();
        if (param.getReceiveType() == 1) {
            log.info("NearbyTalkApi.unreadMsgPageV2 uid：{}", uid);
            nearbyTalkMsg.setUid(uid);
            List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page, size, (p,n) -> nearbyTalkMsgService.getPageByMsg(nearbyTalkMsg,p,n,param.getIdList()), NearbyTalkMsg::getId, msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));
            List<NearbyTalkMsgListReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
            for (NearbyTalkMsg talk : list) {
                if (Objects.nonNull(talk)) {
                    NearbyTalkMsgListReply nearbyTalkUnreadNumReply = new NearbyTalkMsgListReply();
                    BeanUtil.copyProperties(talk, nearbyTalkUnreadNumReply);

                    Integer msgType = talk.getMsgType();
                    if (msgType == 2) {
                        Long commentId = talk.getCommentId();
                        NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                        nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
                    } else {
                        Long commentId = talk.getCommentId();
                        if (Objects.nonNull(commentId)) {
                            NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                            if (Objects.nonNull(byId)) {
                                nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
                            }
                        }
                    }
                    Long talkId = talk.getTalkId();
                    NearbyTalk byId = nearbyTalkService.getById(talkId);
                    if (!canViewTalk(byId, uid)) continue;
                    if (Objects.nonNull(byId)) {
                        nearbyTalkUnreadNumReply.setTalkContent(byId.getContent());
                        nearbyTalkUnreadNumReply.setImg(byId.getImg());
                    }
                    Long relatedUid = talk.getRelatedUid();
                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                    if (Objects.nonNull(userinfo)) {
                        if (!userinfo.getIcon().startsWith("http"))
                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    }
                    nearbyTalkUnreadNumReply.setUserinfo(userinfo);
                    nearbyTalkMsgListReplyList.add(nearbyTalkUnreadNumReply);
                }
            }
            return Result.success(nearbyTalkMsgListReplyList);
        } else if (param.getReceiveType() == 2) {
            log.info("NearbyTalkApi.unreadMsgPageV2 uid：{}", uid);
            nearbyTalkMsg.setRelatedUid(uid);
            List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page, size, (p,n) -> nearbyTalkMsgService.getPageByMsg(nearbyTalkMsg,p,n,param.getIdList()), NearbyTalkMsg::getId, msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));
            List<NearbyTalkMsgListReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
            for (NearbyTalkMsg talk : list) {
                if (Objects.nonNull(talk)) {
                    NearbyTalkMsgListReply nearbyTalkUnreadNumReply = new NearbyTalkMsgListReply();
                    BeanUtil.copyProperties(talk, nearbyTalkUnreadNumReply);

                    Integer msgType = talk.getMsgType();
                    if (msgType == 2) {
                        Long commentId = talk.getCommentId();
                        NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                        nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
                    }
                    Long talkId = talk.getTalkId();
                    NearbyTalk byId = nearbyTalkService.getById(talkId);
                    if (!canViewTalk(byId, uid)) continue;
                    if (Objects.nonNull(byId)) {
                        nearbyTalkUnreadNumReply.setTalkContent(byId.getContent());
                        nearbyTalkUnreadNumReply.setImg(byId.getImg());
                    }
                    Long relatedUid = talk.getRelatedUid();
                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                    if (Objects.nonNull(userinfo)) {
                        if (!userinfo.getIcon().startsWith("http"))
                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    }
                    nearbyTalkUnreadNumReply.setUserinfo(userinfo);
                    nearbyTalkMsgListReplyList.add(nearbyTalkUnreadNumReply);
                }
            }
            return Result.success(nearbyTalkMsgListReplyList);
        } else {

//            List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(param.getPage(), param.getSize(), (p,n) -> nearbyTalkMsgService.getPageByMsg(nearbyTalkMsg,p,n,param.getIdList()), NearbyTalkMsg::getId, msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));
            QueryWrapper<NearbyTalkMsg> nearbyTalkMsgQueryWrapper = new QueryWrapper<>();
            // 如果status不为null，则添加status的查询条件
            if (nearbyTalkMsg.getMsgType() != null) {
                nearbyTalkMsgQueryWrapper.eq("msg_type", nearbyTalkMsg.getMsgType());
            }
//            TODO 拼接sql
            nearbyTalkMsgQueryWrapper
                    .and(wrapper -> wrapper.eq("uid", uid).or().eq("related_uid", uid));
            if (nearbyTalkMsg.getStatus() != null) {
                nearbyTalkMsgQueryWrapper.eq("status", nearbyTalkMsg.getStatus());
            }
            // 按update_time降序排列
            nearbyTalkMsgQueryWrapper.orderByDesc("update_time");
            nearbyTalkMsgQueryWrapper.orderByDesc("id");
            List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page,size,(p,n) -> nearbyTalkMsgService.page(new Page<>(p,n),nearbyTalkMsgQueryWrapper).getRecords(),NearbyTalkMsg::getId,msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));

            List<NearbyTalkMsgListReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
            for (NearbyTalkMsg talk : list) {
                if (Objects.nonNull(talk)) {
                    NearbyTalkMsgListReply nearbyTalkUnreadNumReply = new NearbyTalkMsgListReply();
                    BeanUtil.copyProperties(talk, nearbyTalkUnreadNumReply);

                    Integer msgType = talk.getMsgType();
                    if (msgType == 2) {
                        Long commentId = talk.getCommentId();
                        NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                        if (Objects.nonNull(byId)) {
                            nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
                        }
                    } else {
                        Long commentId = talk.getCommentId();
                        if (Objects.nonNull(commentId)) {
                            NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                            if (Objects.nonNull(byId)) {
                                nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
                            }
                        }
                    }
                    Long talkId = talk.getTalkId();
                    NearbyTalk byId = nearbyTalkService.getById(talkId);
                    if (!canViewTalk(byId, uid)) continue;
                    if (Objects.nonNull(byId)) {
                        nearbyTalkUnreadNumReply.setTalkContent(byId.getContent());
                        nearbyTalkUnreadNumReply.setImg(byId.getImg());
                    }
                    Long relatedUid = talk.getRelatedUid();
                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                    if (Objects.nonNull(userinfo)) {
                        if (!userinfo.getIcon().startsWith("http"))
                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    }
                    nearbyTalkUnreadNumReply.setUserinfo(userinfo);
                    nearbyTalkMsgListReplyList.add(nearbyTalkUnreadNumReply);
                }
            }
            return Result.success(nearbyTalkMsgListReplyList);
        }
    }


    @ApiOperation("说说打赏消息列表")
    @PostMapping("/tipMsgPageV2")
    public Result<List<NearbyTalkMsgRewardReply>> tipMsgPageV2(@RequestHeader Map<String, String> headers,
                                                               @RequestBody NearbyTalkMsgRewardPageParam param) {
        log.info("NearbyTalkApi.tipMsgPageV2 param：{}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        NearbyTalkMsgReward nearbyTalkMsgReward = new NearbyTalkMsgReward();
        if (param.getReceiveType() == 1) {
            nearbyTalkMsgReward.setRelatedUid(uid);
            Integer page = param.getPage();
            Integer size = param.getSize();
            QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<>();
            rewardQueryWrapper
                    .eq(Objects.nonNull(uid), "uid", uid)
                    .eq(Objects.nonNull(nearbyTalkMsgReward.getStatus()), "status", nearbyTalkMsgReward.getStatus())
                    .orderByDesc("update_time");
            rewardQueryWrapper.orderByDesc("id");
        List<NearbyTalkMsgReward> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page,size,(p,n) -> nearbyTalkMsgRewardMapper.selectPage(new Page<>(p,n),rewardQueryWrapper).getRecords(),NearbyTalkMsgReward::getId,msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));

            List<NearbyTalkMsgRewardReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
            for (NearbyTalkMsgReward talk : list) {
                if (Objects.nonNull(talk)) {
                    NearbyTalkMsgRewardReply nearbyTalkMsgRewardReply = new NearbyTalkMsgRewardReply();
                    BeanUtil.copyProperties(talk, nearbyTalkMsgRewardReply);

                    Long talkId = talk.getTalkId();
                    NearbyTalk byId = nearbyTalkService.getById(talkId);
                    if (!canViewTalk(byId, uid)) continue;
                    if (Objects.nonNull(byId)) {
                        nearbyTalkMsgRewardReply.setImg(byId.getImg());
                    }

                    Long relatedUid = talk.getRelatedUid();
                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                    if (Objects.nonNull(userinfo)) {
                        if (!userinfo.getIcon().startsWith("http"))
                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    }
                    nearbyTalkMsgRewardReply.setUserinfo(userinfo);
                    nearbyTalkMsgListReplyList.add(nearbyTalkMsgRewardReply);
                }
            }
            return Result.success(nearbyTalkMsgListReplyList);
        } else if (param.getReceiveType() == 2) {
            nearbyTalkMsgReward.setUid(uid);
            Integer page = param.getPage();
            Integer size = param.getSize();
            QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<>();
            rewardQueryWrapper
                    .eq(Objects.nonNull(uid), "related_uid", uid)
                    .eq(Objects.nonNull(nearbyTalkMsgReward.getStatus()), "status", nearbyTalkMsgReward.getStatus())
                    .orderByDesc("update_time");
            rewardQueryWrapper.orderByDesc("id");
        List<NearbyTalkMsgReward> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page,size,(p,n) -> nearbyTalkMsgRewardMapper.selectPage(new Page<>(p,n),rewardQueryWrapper).getRecords(),NearbyTalkMsgReward::getId,msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));

            List<NearbyTalkMsgRewardReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
            for (NearbyTalkMsgReward talk : list) {
                if (Objects.nonNull(talk)) {
                    NearbyTalkMsgRewardReply nearbyTalkMsgRewardReply = new NearbyTalkMsgRewardReply();
                    BeanUtil.copyProperties(talk, nearbyTalkMsgRewardReply);

                    Long talkId = talk.getTalkId();
                    NearbyTalk byId = nearbyTalkService.getById(talkId);
                    if (!canViewTalk(byId, uid)) continue;
                    if (Objects.nonNull(byId)) {
                        nearbyTalkMsgRewardReply.setImg(byId.getImg());
                    }
                    Long relatedUid = talk.getRelatedUid();
                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                    if (Objects.nonNull(userinfo)) {
                        if (!userinfo.getIcon().startsWith("http"))
                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                    }
                    nearbyTalkMsgRewardReply.setUserinfo(userinfo);
                    nearbyTalkMsgListReplyList.add(nearbyTalkMsgRewardReply);
                }
            }
            return Result.success(nearbyTalkMsgListReplyList);
        }
        Integer page = param.getPage();
        Integer size = param.getSize();
        QueryWrapper<NearbyTalkMsgReward> rewardQueryWrapper = new QueryWrapper<>();
        rewardQueryWrapper
                .eq("uid", uid)
                .or()
                .eq("related_uid", uid);
        // 如果status不为null，则添加status的查询条件
        if (nearbyTalkMsgReward.getStatus() != null) {
            rewardQueryWrapper.eq("status", nearbyTalkMsgReward.getStatus());
        }
        // 按update_time降序排列
        rewardQueryWrapper.orderByDesc("update_time");
        rewardQueryWrapper.orderByDesc("id");
        List<NearbyTalkMsgReward> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(page,size,(p,n) -> nearbyTalkMsgRewardMapper.selectPage(new Page<>(p,n),rewardQueryWrapper).getRecords(),NearbyTalkMsgReward::getId,msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));

        List<NearbyTalkMsgRewardReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
        for (NearbyTalkMsgReward talk : list) {
            if (Objects.nonNull(talk)) {
                NearbyTalkMsgRewardReply nearbyTalkMsgRewardReply = new NearbyTalkMsgRewardReply();
                BeanUtil.copyProperties(talk, nearbyTalkMsgRewardReply);

                Long talkId = talk.getTalkId();
                NearbyTalk byId = nearbyTalkService.getById(talkId);
                if (!canViewTalk(byId, uid)) continue;
                if (Objects.nonNull(byId)) {
                    nearbyTalkMsgRewardReply.setImg(byId.getImg());
                }
                Long relatedUid = talk.getRelatedUid();
                Userinfo userinfo = userinfoService.selectByUid(relatedUid);
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                nearbyTalkMsgRewardReply.setUserinfo(userinfo);
                nearbyTalkMsgListReplyList.add(nearbyTalkMsgRewardReply);
            }
        }
        return Result.success(nearbyTalkMsgListReplyList);
    }


    @ApiOperation("未读消息列表")
    @PostMapping("/unreadMsgPage")
    public Result<List<NearbyTalkMsgListReply>> unreadMsgPage(@RequestHeader Map<String, String> headers,
                                                              @RequestBody NearbyTalkMsgPageParam param) {
        log.info("NearbyTalkApi.unreadMsgPage param：{}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalkMsg nearbyTalkMsg = new NearbyTalkMsg();
        nearbyTalkMsg.setUid(uid);
        nearbyTalkMsg.setStatus(param.getStatus());
//        nearbyTalkMsg.setMsgType(param.getMsgType());

        List<NearbyTalkMsg> list = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(param.getPage(), param.getSize(), (p,n) -> nearbyTalkMsgService.getPageByMsg(nearbyTalkMsg,p,n,param.getIdList()), NearbyTalkMsg::getId, msg -> canViewTalk(nearbyTalkService.getById(msg.getTalkId()),uid));
        List<NearbyTalkMsgListReply> nearbyTalkMsgListReplyList = Lists.newArrayList();
        for (NearbyTalkMsg talk : list) {
            NearbyTalkMsgListReply nearbyTalkUnreadNumReply = new NearbyTalkMsgListReply();
            BeanUtil.copyProperties(talk, nearbyTalkUnreadNumReply);

            Integer msgType = talk.getMsgType();
            if (msgType == 2) {
                Long commentId = talk.getCommentId();
                NearbyTalkComment byId = nearbyTalkCommentService.getById(commentId);
                nearbyTalkUnreadNumReply.setCommentContent(byId.getCommentContent());
            }
            Long talkId = talk.getTalkId();
            NearbyTalk byId = nearbyTalkService.getById(talkId);
            if (!canViewTalk(byId, uid)) continue;
            if (Objects.nonNull(byId)) {
                nearbyTalkUnreadNumReply.setTalkContent(byId.getContent());
                nearbyTalkUnreadNumReply.setImg(byId.getImg());
            }

            Long relatedUid = talk.getRelatedUid();
            Userinfo userinfo = userinfoService.selectByUid(relatedUid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkUnreadNumReply.setUserinfo(userinfo);
            nearbyTalkMsgListReplyList.add(nearbyTalkUnreadNumReply);
        }
        return Result.success(nearbyTalkMsgListReplyList);

    }

    @ApiOperation("获取热搜榜列表")
    @PostMapping("/hotSearch")
    public Result<List<HotSearchReply>> getHotSearch(@RequestHeader Map<String, String> headers) {
        log.info("NearbyTalkApi.getHotSearch");
        Long uid = userService.getUidByToken(getToken(headers));

        // todo 过滤空值
        RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
//        hotSearchSet.clear();
        Collection<ScoredEntry<String>> topEntries = hotSearchSet.entryRangeReversed(0, 10);
        // 将结果转换为只包含关键词的列表，便于显示和进一步处理
        List<HotSearchReply> topKeywordList = topEntries.stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().trim().isEmpty() && !entry.getValue().equals("null")) // 过滤 null、空值和 "null"
                .map(entry -> new HotSearchReply(entry.getValue(), entry.getScore() != null ? entry.getScore().intValue() : 0))
                .collect(Collectors.toList());

        log.info("NearbyTalkApi.getHotSearch topKeywordList={}", topKeywordList);
        return Result.success(topKeywordList);
    }

    @Scheduled(cron = "0 0 0 ? * SUN") // 每周日午夜清理一次
    public void clearHotSearchCache() {
        RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
        hotSearchSet.clear();
        log.info("Hot search cache cleared");
    }

    @Scheduled(cron = "0 0 0 1 * ?") // 每月午夜清理一次
    public void deleteKeysWithPrefix() {
        String prefix = "mixun-api:feed_nearby_talk:";
        RKeys keys = redissonClient.getKeys();
        Iterable<String> keysWithPrefix = keys.getKeysByPattern(prefix + "*");
        for (String key : keysWithPrefix) {
            redissonClient.getScoredSortedSet(key).delete();
        }
        System.out.println("定期删除关注数据的key: " + prefix);
    }

    @ApiOperation("说说搜索~")
    @PostMapping("/search")
    public Result<List<NearbyTalkListReply>> search(@RequestHeader Map<String, String> headers,
                                                    @RequestBody @Valid NearbyTalkSearchPageParam param) {
        log.info("NearbyTalkApi.search param: {}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        if (param.getContent().isEmpty()) {
            return Result.failure("content参数不能为空");
        }
//        说说表
        NearbyTalk nearbyTalk = new NearbyTalk();
        nearbyTalk.setContent(param.getContent());

        // 将搜索词汇写入Redis zset数据类型中
        if (Objects.nonNull(param.getContent())) {
            RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
//            hotSearchSet.add(1,param.getContent());
            log.info("NearbyTalkApi.search param.getContent(): {}", param.getContent());
            hotSearchSet.addScore(param.getContent(), 1);  //增加搜索次数，每次增加1
        }

        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uidBy, (p, n) -> nearbyTalkService.getPage(nearbyTalk, p, n, param.getSortType(), null));
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uidBy)) continue;
//            扩展用户信息
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
//            是否已点赞
            nearbyTalkListReply.setIsLike(false);
//            点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
//            类型 1点赞 2分享
            nearbyTalkLikeShare.setType(1);
//            如果点赞设置为true
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) {
                nearbyTalkListReply.setIsLike(true);
            }
            list.add(nearbyTalkListReply);

            // 说说表浏览量+1
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }

        }
//        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
        return Result.success(list);
    }


    @ApiOperation("说说搜索V2")
    @PostMapping("/searchV2")
    public Result<List<NearbyTalkListReply>> searchV2(@RequestHeader Map<String, String> headers,
                                                      @RequestBody @Valid NearbyTalkPageV1Param param) {
        log.info("NearbyTalkApi.searchV2 param: {}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        if (param.getContent().isEmpty()) {
//            return Result.failure("content参数不能为空");
//        }
//        说说表
        NearbyTalk nearbyTalk = new NearbyTalk();
        nearbyTalk.setContent(param.getContent());

        // 将搜索词汇写入Redis zset数据类型中
        if (Objects.nonNull(param.getContent()) && !param.getContent().matches("[\\w]+")) {
            RScoredSortedSet<String> hotSearchSet = redissonClient.getScoredSortedSet(RedisKeys.HOT_SEARCH_ZSET);
            log.info("NearbyTalkApi.search param.getContent(): {}", param.getContent());
            hotSearchSet.addScore(param.getContent(), 1);  //增加搜索次数，每次增加1
        }

        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uidBy, (p, n) -> nearbyTalkService.getPageSearchV2(nearbyTalk, candidatePage(param, p, n, NearbyTalkPageV1Param.class)));
        List<NearbyTalkListReply> list = Lists.newArrayList();
        for (NearbyTalk talk : page) {
            if (!canViewTalk(talk, uidBy)) continue;
//            扩展用户信息
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            Long uid = talk.getUid();
            Userinfo userinfo = userinfoService.selectByUid(uid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
//            是否已点赞
            nearbyTalkListReply.setIsLike(false);
//            点赞分享表
            NearbyTalkLikeShare nearbyTalkLikeShare = new NearbyTalkLikeShare();
            nearbyTalkLikeShare.setTalkId(talk.getId());
            nearbyTalkLikeShare.setUid(uid);
//            类型 1点赞 2分享
            nearbyTalkLikeShare.setType(1);
//            如果点赞设置为true
            List<NearbyTalkLikeShare> likeShareList = nearbyTalkLikeShareService.getList(nearbyTalkLikeShare);
            if (CollUtil.isNotEmpty(likeShareList)) {
                nearbyTalkListReply.setIsLike(true);
            }
            list.add(nearbyTalkListReply);

            // 说说表浏览量+1
            if (uid.equals(talk.getUid())) {
                talk.setPv(talk.getPv() + 1);
                nearbyTalkService.updateById(talk);
            }

        }
//        eventTrackLogService.insert(uidBy, "nearby_talk_list", EventTypeEnum.nearby_page, commonParam);
        return Result.success(list);
    }


    @ApiOperation("说说评论列表")
    @PostMapping("/commentList")
    public Result<List<NearbyTalkComment>> commentList(@RequestHeader Map<String, String> headers,
                                                       @RequestBody @Valid NearbyTalkPageParam param) {
        Long viewerUid = userService.getUidByToken(getToken(headers));
        log.info("NearbyTalkApi.commentList param={}", param);
        List<NearbyTalkComment> page = com.ruoyi.mixun.integration.MixunVisibleTalkPager.visible(param.getPage(), param.getSize(), (p,n) -> nearbyTalkCommentService.getCommentPage(p,n), NearbyTalkComment::getId, comment -> canViewTalk(nearbyTalkService.getById(comment.getTalkId()), viewerUid));

        return Result.success(page.stream().filter(comment -> canViewTalk(nearbyTalkService.getById(comment.getTalkId()), viewerUid)).collect(Collectors.toList()));
    }

    @ApiOperation("说说打赏")
    @PostMapping("/talkAboutReward")
    public Result<Integer> talkAboutReward(@RequestHeader Map<String, String> headers,
                                           @RequestBody @Valid NearbyTalkRewardParam param) throws InterruptedException {
        log.info("NearbyTalkApi.talkAboutReward param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long talkId = param.getTalkId();
        Integer paramCoinAmount = param.getCoinAmount();
        NearbyTalk byId = nearbyTalkService.getById(talkId);
        if (!canViewTalk(byId, uid)) return Result.failure("说说不存在或无权访问");
        Long talkUid = 0L;
        Long byIdTalk = 0L;
        if (Objects.nonNull(byId)) {
            talkUid = byId.getUid();
            byIdTalk = byId.getId();
        }

        if (uid.equals(talkUid)) {
            return Result.failure("不能给自己说说打赏");
        }

        //          TODO redis计算金额 角
//        String key = RedisKeys.AMOUNT_CONSUMPTION +uid.toString();
        String key = "mixun-api:amount_consumption:" + uid.toString();
        RBucket<Long> currentAmountBucket = redissonClient.getBucket(key);

        try {
            log.info("打赏金额 key={}", key);

            // 获取当前金额
            Long currentAmount = currentAmountBucket.get();
            log.info("打赏金额 Current amount={}", currentAmount);
            if (currentAmount == null) {
                currentAmount = 0L;
            }
            int result;
            // 根据金额返回结果
            String ResultKey = "mixun-api:amount_exist:" + uid + LocalDate.now();

            RBucket<Integer> bucket = redissonClient.getBucket(ResultKey);
            Integer existingResult = bucket.get();
            if (existingResult == null) {
                if (currentAmount >= 300000) {

                    // 计算到当天24:00剩余的秒数
                    LocalDateTime now = LocalDateTime.now();
                    LocalDateTime midnight = LocalDateTime.of(LocalDate.now(), LocalTime.MIDNIGHT).plusDays(1);
                    long secondsUntilMidnight = Duration.between(now, midnight).getSeconds();
                    result = 1;
                    bucket.set(result, secondsUntilMidnight, TimeUnit.SECONDS);  // 设置过期时间为当天24:00
                    log.info("打赏金额限制 result={}", result);
                    return Result.success(1);
                }
            }

            if (currentAmount > 600000) {
                return Result.failure("你已到达今日打赏上限，请明日再打赏");
            }

            // 计算新的金额
            Long newAmount = currentAmount + paramCoinAmount;
            log.info("打赏金额 newAmount amount={}", newAmount);

            // 设置新的金额到 Redis 中
            currentAmountBucket.set(newAmount);

            // 计算当前时间到当天结束的时间间隔，并考虑时区
            ZoneId zoneId = ZoneId.systemDefault();
            ZonedDateTime now = ZonedDateTime.now(zoneId);
            ZonedDateTime endOfDay = now.toLocalDate().atTime(23, 59, 59, 999999999).atZone(zoneId);
            log.info("LocalDateTime={}", endOfDay);

            Duration duration = Duration.between(now, endOfDay);

            // 计算过期时间的 Unix 时间戳（秒级）
            long expireTimestamp = now.plus(duration).toEpochSecond();
            log.info("计算出的过期时间戳: {}", expireTimestamp);

            // 设置过期时间
            RExpirable rExpire = (RExpirable) currentAmountBucket;
            boolean expirationSet = rExpire.expireAt(expireTimestamp * 1000);
            log.info("过期时间设置成功: {}", expirationSet);

            log.info("成功更新 Redis 中的金额和过期时间");
        } catch (Exception e) {
            log.error("处理 Redis 操作时出现异常: {}", e.getMessage(), e);
            throw new RuntimeException("处理 Redis 操作时出现异常", e);
        }

        Integer aggregated = userWalletBalanceService.aggregatePayment(uid, paramCoinAmount, "打赏消耗", 7);
        if (aggregated > 0) {
            QueryWrapper<NearbyTalkReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("uid", uid).eq("talk_id", talkId);
            NearbyTalkReward one = nearbyTalkRewardService.getOne(rewardQueryWrapper);
            if (Objects.nonNull(one)) {
                one.setAnonymity(param.getAnonymity());
                one.setCoinAmount(one.getCoinAmount() + paramCoinAmount);
                one.setUpdateAt(LocalDateTime.now());
                nearbyTalkRewardService.updateById(one);
            } else {
                NearbyTalkReward nearbyTalkReward = new NearbyTalkReward();
                BeanUtils.copyProperties(param, nearbyTalkReward);
                nearbyTalkReward.setUid(uid);
                nearbyTalkReward.setRelatedId(talkUid);
//        nearbyTalkReward.setTalkId(param.getTalkId());
//        nearbyTalkReward.setCoinAmount(param.getCoinAmount());
                nearbyTalkReward.setCreateAt(LocalDateTime.now());
                nearbyTalkRewardService.save(nearbyTalkReward);
            }

            QueryWrapper<ProductCommon> commonQueryWrapper = new QueryWrapper<ProductCommon>().eq("uid", uid).eq("product_id", param.getProductId());
            ProductCommon productCommon = productCommonService.getOne(commonQueryWrapper);
            if (Objects.nonNull(productCommon)) {
                productCommon.setUpdateAt(LocalDateTime.now());
                productCommonService.updateById(productCommon);
            } else {
                ProductCommon productCommon1 = new ProductCommon();
                productCommon1.setUid(uid);
                productCommon1.setProductId(param.getProductId());
                productCommon1.setCreateAt(LocalDateTime.now());
                productCommon1.setUpdateAt(LocalDateTime.now());
                productCommonService.save(productCommon1);
            }

            QueryWrapper<UserWalletBalance> balanceQueryWrapper = new QueryWrapper<UserWalletBalance>().eq("uid", talkUid);
            UserWalletBalance userWalletBalance = userWalletBalanceService.getOne(balanceQueryWrapper);
//            userWalletBalance.setRevenuePoints(userWalletBalance.getRevenuePoints() + 5);

            BigDecimal paramCoinAmountDecimal = new BigDecimal(paramCoinAmount);
            BigDecimal money = paramCoinAmountDecimal.divide(BigDecimal.valueOf(2), 2, RoundingMode.DOWN);
            BigDecimal moneyDivided = money.divide(BigDecimal.TEN, 2, RoundingMode.DOWN);

//        log.info("提现 moneyDivided = {}", moneyDivided);
            userWalletBalance.setSecretMoney(userWalletBalance.getSecretMoney().add(moneyDivided));
            userWalletBalanceService.updateById(userWalletBalance);

//        TODO 记录收益日志
            UserWalletLog userWalletLog = new UserWalletLog();
            userWalletLog.setUid(talkUid);
            userWalletLog.setLogType(2);
            userWalletLog.setDetailType(3);
            userWalletLog.setDetailDesc("打赏收益");

            userWalletLog.setSecretMoney(moneyDivided);
            userWalletLog.setCreateAt(LocalDateTime.now());
            walletLogDao.save(userWalletLog);

            QueryWrapper<ProductRewards> productWrapper = new QueryWrapper<ProductRewards>().eq("product_id", param.getProductId());
            ProductRewards productRewards = productRewardsMapper.selectOne(productWrapper);
            //            记录打赏消息
            NearbyTalkMsgReward nearbyTalkMsgReward = new NearbyTalkMsgReward();
            nearbyTalkMsgReward.setUid(talkUid);//谁的消息ff
            nearbyTalkMsgReward.setRelatedUid(uid);//谁发起的
            nearbyTalkMsgReward.setTalkId(byIdTalk);
            nearbyTalkMsgReward.setAmount(1);
            nearbyTalkMsgReward.setMoney(paramCoinAmount);
            nearbyTalkMsgReward.setIcon(productRewards.getIcon());
            nearbyTalkMsgReward.setContent(productRewards.getProductName());
            nearbyTalkMsgReward.setUpdateTime(DateTime.now());
            nearbyTalkMsgRewardMapper.insert(nearbyTalkMsgReward);
        } else {
            return Result.failure("您的余额不足！");
        }


        return Result.success(0);
    }


    @ApiOperation("打赏礼物列表")
    @PostMapping("/rewardGiftList")
    public Result<List<ProductRewards>> rewardGiftList(@RequestHeader Map<String, String> headers) {
        log.info("NearbyTalkApi.rewardGiftList ");
        Long uid = userService.getUidByToken(getToken(headers));

//        TODO 添加缓存
        QueryWrapper<ProductRewards> productRewardsQueryWrapper = new QueryWrapper<>();
        productRewardsQueryWrapper.orderByAsc("product_price");
        List<ProductRewards> productRewards = productRewardsMapper.selectList(productRewardsQueryWrapper);
        return Result.success(productRewards);
    }


    @ApiOperation("我的常用礼物列表")
    @PostMapping("/CommonGift")
    public Result<List<ProductRewards>> CommonGift(@RequestHeader Map<String, String> headers) {
        log.info("NearbyTalkApi.CommonGift ");
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<ProductCommon> productCommonQueryWrapper = new QueryWrapper<ProductCommon>().eq("uid", uid).orderByDesc("update_at");
        List<ProductCommon> list = productCommonService.list(productCommonQueryWrapper);
        List<Long> productIds = list.stream()
                .map(ProductCommon::getProductId)
                .collect(Collectors.toList());

        List<ProductRewards> rewards = new ArrayList<>();
        for (Long pid : productIds) {
            QueryWrapper<ProductRewards> wrapper = new QueryWrapper<ProductRewards>().eq("product_id", pid);
            ProductRewards productRewards = productRewardsMapper.selectOne(wrapper);
            rewards.add(productRewards);
        }
        return Result.success(rewards);
    }

    @ApiOperation("打赏留言接口")
    @PostMapping("/tipMessage")
    public Result<Void> tipMessage(@RequestHeader Map<String, String> headers, @RequestBody @Valid LeaveMessageParam param) {
        log.info("NearbyTalkApi.tipMessage param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getId()), uid)) return Result.failure("说说不存在或无权访问");
        Long talkId = param.getId();

        QueryWrapper<NearbyTalkReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("uid", uid).eq("talk_id", talkId);
        NearbyTalkReward one = nearbyTalkRewardService.getOne(rewardQueryWrapper);
        if (Objects.nonNull(one)) {
            if (one.getCoinAmount() > 10) {
                one.setLeaveMessage(param.getLeaveMessage());
                nearbyTalkRewardService.updateById(one);

                NearbyTalkMsgReward nearbyTalkMsgReward = new NearbyTalkMsgReward();
                nearbyTalkMsgReward.setUid(one.getRelatedId());//谁的消息ff
                nearbyTalkMsgReward.setRelatedUid(uid);//谁发起的
                nearbyTalkMsgReward.setTalkId(one.getTalkId());
                nearbyTalkMsgReward.setContent(param.getLeaveMessage());
                nearbyTalkMsgReward.setUpdateTime(DateTime.now());
                nearbyTalkMsgRewardMapper.insert(nearbyTalkMsgReward);
            } else {
                return Result.failure("您打赏不够10密币！");
            }

        } else {
            return Result.failure("您还未打赏！");
        }
        return Result.success();
    }


    @ApiOperation("留言回复接口")
    @PostMapping("/leaveMessageReply")
    public Result<Void> leaveMessageReply(@RequestHeader Map<String, String> headers, @RequestBody @Valid LeaveMessageParam param) {
        log.info("NearbyTalkApi.leaveMessageReply param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getId()), uid)) return Result.failure("说说不存在或无权访问");
        Long talkId = param.getId();
        String leaveMessage = param.getLeaveMessage();

        QueryWrapper<NearbyTalkReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("uid", uid).eq("talk_id", talkId);
        NearbyTalkReward one = nearbyTalkRewardService.getOne(rewardQueryWrapper);
        if (StringUtils.isNotBlank(leaveMessage)) {
            if (Objects.nonNull(one)) {
                Long oneUid = one.getUid();
                QueryWrapper<Userinfo> wrapper = new QueryWrapper<>();
                wrapper.eq("uid", oneUid);
                Userinfo userinfo = userinfoService.getOne(wrapper);

                NearbyTalkMsgReward nearbyTalkMsgReward = new NearbyTalkMsgReward();
                nearbyTalkMsgReward.setUid(one.getRelatedId());//谁的消息ff
                nearbyTalkMsgReward.setRelatedUid(uid);//谁发起的
                nearbyTalkMsgReward.setTalkId(one.getTalkId());
                nearbyTalkMsgReward.setContent(param.getLeaveMessage());
                nearbyTalkMsgReward.setPayName(userinfo.getNickname());
                nearbyTalkMsgReward.setUpdateTime(DateTime.now());

                nearbyTalkMsgRewardMapper.insert(nearbyTalkMsgReward);
            }
        }
        return Result.success();
    }


    @ApiOperation("查询当前用户打赏信息")
    @PostMapping("/tipInformationCurrent")
    public Result<RewardListReply> tipInformationCurrent(@RequestHeader Map<String, String> headers, @RequestBody @Valid LeaveMessageParam param) {
        log.info("NearbyTalkApi.tipInformationCurrent param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getId()), uid)) return Result.failure("说说不存在或无权访问");
        Long talkId = param.getId();

        QueryWrapper<NearbyTalkReward> rewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("uid", uid).eq("talk_id", talkId);
        NearbyTalkReward one = nearbyTalkRewardService.getOne(rewardQueryWrapper);
        RewardListReply rewardListReply = new RewardListReply();
        if (Objects.nonNull(one)) {
            BeanUtil.copyProperties(one, rewardListReply);
        }

        Userinfo userinfo = userinfoService.selectByUid(uid);
        rewardListReply.setUserinfo(userinfo);
        if (Objects.nonNull(userinfo)) {
            if (!userinfo.getIcon().startsWith("http"))
                userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
        }
        return Result.success(rewardListReply);
    }


    @ApiOperation("打赏排行榜列表")
    @PostMapping("/rewardList")
    public Result<List<RewardListReply>> rewardList(@RequestHeader Map<String, String> headers, @RequestBody @Valid NearbyTalkParam param) {
        log.info("NearbyTalkApi.rewardList param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        if (!canViewTalk(nearbyTalkService.getById(param.getId()), uid)) return Result.failure("说说不存在或无权访问");
        QueryWrapper<NearbyTalkReward> nearbyTalkRewardQueryWrapper = new QueryWrapper<NearbyTalkReward>().eq("talk_id", param.getId())
                .orderByDesc("coin_amount");
        List<NearbyTalkReward> nearbyTalkRewardList = nearbyTalkRewardService.list(nearbyTalkRewardQueryWrapper);

        List<RewardListReply> list = Lists.newArrayList();
        for (NearbyTalkReward nearbyTalkReward : nearbyTalkRewardList) {
            //            扩展用户信息
            RewardListReply rewardListReply = new RewardListReply();
            BeanUtil.copyProperties(nearbyTalkReward, rewardListReply);
            Long uidDB = nearbyTalkReward.getUid();
//            TODO 匿名打赏
            Integer anonymity = nearbyTalkReward.getAnonymity();
            if (anonymity > 0) {
                Userinfo userinfo = new Userinfo();
                userinfo.setNickname("***");
                userinfo.setIcon("https://img.yxrl.cc/prod/common/avatar.png");
                rewardListReply.setUserinfo(userinfo);
            } else {
                Userinfo userinfo = userinfoService.selectByUid(uidDB);
                if (Objects.nonNull(userinfo)) {
                    if (!userinfo.getIcon().startsWith("http"))
                        userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
                }
                rewardListReply.setUserinfo(userinfo);
            }
            list.add(rewardListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("查询修改信息")
    @PostMapping("/queryModification")
    public Result<NearbyTalk> queryModification(@RequestHeader Map<String, String> headers, @RequestBody @Valid NearbyTalkParam param) {
        log.info("NearbyTalkApi.queryModification param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long talkId = param.getId();

        NearbyTalk byId = nearbyTalkService.getById(talkId);
        if (byId == null || !uid.equals(byId.getUid())) return Result.failure("说说不存在或无权修改");
        Integer open = byId.getOpen();
        if (Integer.valueOf(1).equals(open)) {
            return Result.success(byId);
        } else {
            String notAnyoneSee = byId.getNotAnyoneSee();
            String anyoneSee = byId.getAnyoneSee();
            Integer onlyOneself = byId.getOnlyOneself();
            String onlyCircle = byId.getOnlyCircle();
            Integer onlyFans = byId.getOnlyFans();
            Integer memberLevel = byId.getMemberLevel();

            if (StringUtils.isNotBlank(notAnyoneSee)){
                String name;
                if (!notAnyoneSee.contains(",")){
                    name = userinfoService.selectNicknameByUId(Long.valueOf(notAnyoneSee));
                    log.info("数据库 name={}", name);
                }else {
                    //使用stringBuilder存储name
                    StringBuilder sb = new StringBuilder();
                    String[] split = notAnyoneSee.split(",");
                    for (String s : split) {
                        String nickname = userinfoService.selectNicknameByUId(Long.valueOf(s));
                        sb.append(nickname).append(",");
                    }
                    //去掉最后一个逗号
                    sb.deleteCharAt(sb.length() - 1);
                    name = sb.toString();
                }
                log.info("name={}", name);
                byId.setNotAnyoneSee(name);
            }else if (StringUtils.isNotBlank(anyoneSee)){
                String name;
                if (!anyoneSee.contains(",")){
                    name = userinfoService.selectNicknameByUId(Long.valueOf(anyoneSee));
                }else {
                    //使用stringBuilder存储name
                    StringBuilder sb = new StringBuilder();
                    String[] split = anyoneSee.split(",");
                    for (String s : split) {
                        String nickname = userinfoService.selectNicknameByUId(Long.valueOf(anyoneSee));
                        sb.append(nickname).append(",");
                    }
                    //去掉最后一个逗号
                    sb.deleteCharAt(sb.length() - 1);
                    name = sb.toString();
                }
                byId.setAnyoneSee(name);
            }else if (onlyOneself != 0){
                byId.setOnlyOneself(onlyOneself);
            }else if (onlyFans != 0){
                byId.setOnlyFans(onlyFans);
            } else if (Objects.nonNull(memberLevel)){
                byId.setMemberLevel(memberLevel);
            } else if (StringUtils.isNotBlank(onlyCircle)){
                String name;
                if (!onlyCircle.contains(",")){
                    ChatCircle circle = chatCircleService.getById(onlyCircle);
                    name = circle.getName();
                }else {
                    //使用stringBuilder存储name
                    StringBuilder sb = new StringBuilder();
                    String[] split = onlyCircle.split(",");
                    for (String s : split) {
                        ChatCircle circle = chatCircleService.getById(s);
                        String nickname = circle.getName();
                        sb.append(nickname).append(",");
                    }
                    //去掉最后一个逗号
                    sb.deleteCharAt(sb.length() - 1);
                    name = sb.toString();
                }
                byId.setOnlyCircle(name);
            }
        }
        return Result.success(byId);
    }



    @ApiOperation("添加说说分组")
    @PostMapping("/addTalkGroup")
    public Result<Void> addTalkGroup(@RequestHeader Map<String, String> headers, @RequestBody @Valid NearbyTalkGroupParam param) {
        log.info("NearbyTalkApi.addTalkGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        NearbyTalkGroup nearbyTalkGroup = new NearbyTalkGroup();
        nearbyTalkGroup.setUid(uid);
        nearbyTalkGroup.setGroupName(param.getGroupName());
        boolean b = nearbyTalkGroupService.save(nearbyTalkGroup);
        if (!b) {
            return Result.failure("添加失败");
        }
        return Result.success();
    }

    @ApiOperation("修改说说分组")
    @PostMapping("/modifyTalkGroup")
    public Result<Void> modifyTalkGroup(@RequestHeader Map<String, String> headers,@RequestBody @Valid NearbyTalkGroupParam param) {
        log.info("NearbyTalkApi.modifyTalkGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long id = param.getId();
        String groupName = param.getGroupName();
        if (ownedTalkGroup(id, uid) == null) return Result.failure("分组不存在或无权操作");
        UpdateWrapper<NearbyTalkGroup> updateWrapper = new UpdateWrapper<NearbyTalkGroup>()
                .eq("id", id)
                .eq("uid", uid)
                .set("group_name", groupName);
        boolean update = nearbyTalkGroupService.update(updateWrapper);
        if (!update) {
            return Result.failure("修改失败");
        }
        return Result.success();
    }

    @ApiOperation("删除说说分组")
    @PostMapping("/delTalkGroup")
    public Result<Void> delTalkGroup(@RequestHeader Map<String, String> headers ,@RequestBody @Valid NearbyTalkGroupParam param) {
        log.info("NearbyTalkApi.delTalkGroup param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long id = param.getId();

        if (ownedTalkGroup(id, uid) == null) return Result.failure("分组不存在或无权操作");
        nearbyTalkGroupService.delTalkGroup(id);
        return Result.success();
    }

    @ApiOperation("查询说说分组")
    @PostMapping("/queryTalkGroup")
    public Result<List<NearbyTalkGroup>> queryTalkGroup(@RequestHeader Map<String, String> headers) {
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<NearbyTalkGroup> queryWrapper = new QueryWrapper<NearbyTalkGroup>()
                .eq("uid", uid);
        List<NearbyTalkGroup> list = nearbyTalkGroupService.list(queryWrapper);
        return Result.success(list);
    }



    @ApiOperation("根据分组查询说说")
    @PostMapping("/accordingGroupQuery")
    public Result<List<NearbyTalkListReply>> accordingGroupQuery(@RequestHeader Map<String, String> headers,@RequestBody IdPageParam param) {
        log.info("NearbyTalkApi.accordingGroupQuery param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Long id = param.getId();
        List<NearbyTalkListReply> list = Lists.newArrayList();

        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
        if (id == 0){
            //查询用户点赞的说说
            QueryWrapper<NearbyTalkLikeShare> talkMsgQueryWrapper = new QueryWrapper<NearbyTalkLikeShare>()
                    .eq("uid", uid)
                    .eq("type", 1);
            List<NearbyTalkLikeShare> likeShares = nearbyTalkLikeShareService.list(talkMsgQueryWrapper);
            if(likeShares.isEmpty()){
                //返回空集合
                return Result.success(list);
            }
            List<Long> talkByIds = likeShares.stream()
                    .map(NearbyTalkLikeShare::getTalkId)
                    .collect(Collectors.toList());

            talkQueryWrapper.in("id", talkByIds);
            talkQueryWrapper.eq("deleted", 1);
        }else {
            //查询该分组下的说说id
            NearbyTalkGroup byId = ownedTalkGroup(id, uid);
            if (byId == null) return Result.failure("分组不存在或无权操作");
            String talkIds = byId.getTalkIds();
            if (StringUtils.isBlank(talkIds)) return Result.success(list);
            List<String> talkByIds = JSON.parseObject(talkIds, new TypeReference<List<String>>() {});
            if (talkByIds == null || talkByIds.isEmpty()) return Result.success(list);

            talkQueryWrapper.in("id", talkByIds);
            talkQueryWrapper.eq("deleted", 0);
        }
        talkQueryWrapper.orderByDesc("create_time").orderByDesc("id");


        List<NearbyTalk> page = visiblePage(param.getPage(), param.getSize(), uid, (p, n) -> nearbyTalkService.page(new Page<>(p,n), talkQueryWrapper).getRecords());

        for (NearbyTalk talk : page) {

            if (!canViewTalk(talk, uid)) continue;
            NearbyTalkListReply nearbyTalkListReply = new NearbyTalkListReply();
            BeanUtil.copyProperties(talk, nearbyTalkListReply);
            Userinfo userinfo = userinfoService.selectByUid(talk.getUid());
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            nearbyTalkListReply.setUserinfo(userinfo);
            list.add(nearbyTalkListReply);
        }
        return Result.success(list);
    }


    @ApiOperation("分组添加说说")
    @PostMapping("/addTalkGroupTalk")
    public Result<Void> addTalkGroupTalk(@RequestHeader Map<String, String> headers ,@RequestBody NearbyTalkGroupAddParam param) {
        log.info("NearbyTalkApi.addTalkGroupTalk param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long id = param.getId();
        List<Long> talkIds = param.getTalkIds();
        NearbyTalkGroup owned = ownedTalkGroup(id, uid);
        if (owned == null) return Result.failure("分组不存在或无权操作");
        if (talkIds == null || talkIds.isEmpty()) return Result.failure("请选择说说");
        //集合转json字符串
        String json = JSON.toJSONString(talkIds);

        NearbyTalkGroup one = owned;
        if (Objects.nonNull(one)){
            String oneTalkIds = one.getTalkIds();
            if (StringUtils.isNotBlank(oneTalkIds)){
                List<Long> ids = JSON.parseArray(oneTalkIds, Long.class);
                //转换成set集合
                Set<Long> set = new HashSet<>(ids);
                set.addAll(talkIds);
                json = JSON.toJSONString(set);
            }else {
                json = JSON.toJSONString(talkIds);
            }
        }
        UpdateWrapper<NearbyTalkGroup> updateWrapper = new UpdateWrapper<NearbyTalkGroup>().eq("id", id).eq("uid", uid).set("talk_ids", json);
        boolean update = nearbyTalkGroupService.update(updateWrapper);
        if (!update) {
            return Result.failure("修改失败");
        }
        return Result.success();
    }


    @ApiOperation("分组删除说说")
    @PostMapping("/delTalkGroupTalk")
    public Result<Void> delTalkGroupTalk(@RequestHeader Map<String, String> headers ,@RequestBody NearbyTalkGroupAddParam param) {
        log.info("NearbyTalkApi.delTalkGroupTalk param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        Long id = param.getId();

        List<Long> talkIds = param.getTalkIds();
        NearbyTalkGroup owned = ownedTalkGroup(id, uid);
        if (owned == null) return Result.failure("分组不存在或无权操作");
        if (talkIds == null || talkIds.isEmpty()) return Result.failure("请选择说说");
        //集合转json字符串
        String json = JSON.toJSONString(talkIds);

        NearbyTalkGroup one = owned;
        if (Objects.nonNull(one)){
            String oneTalkIds = one.getTalkIds();
            if (StringUtils.isNotBlank(oneTalkIds)){
                List<Long> ids = JSON.parseArray(oneTalkIds, Long.class);
                //转换成set集合
                Set<Long> set = new HashSet<>(ids);
                talkIds.forEach(set::remove);
                json = JSON.toJSONString(set);
            }else {
                return Result.failure("该说说已被移除！");
            }
        }
        UpdateWrapper<NearbyTalkGroup> updateWrapper = new UpdateWrapper<NearbyTalkGroup>()
                .eq("id", id)
                .eq("uid", uid)
                .set("talk_ids", json);
        boolean update = nearbyTalkGroupService.update(updateWrapper);
        if (!update) {
            return Result.failure("移除失败");
        }
        return Result.success();
    }

    /** 分组ID只在当前会员归属范围内解析，缺失与越权返回相同结果。 */
    private NearbyTalkGroup ownedTalkGroup(Long id, Long uid) {
        if (id == null || id <= 0 || uid == null) return null;
        NearbyTalkGroup group = nearbyTalkGroupService.getOne(new QueryWrapper<NearbyTalkGroup>().eq("id", id).eq("uid", uid));
        return group != null && Objects.equals(uid, group.getUid()) ? group : null;
    }





}



