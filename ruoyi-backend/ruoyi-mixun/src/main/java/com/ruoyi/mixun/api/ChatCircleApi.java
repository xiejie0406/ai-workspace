package com.ruoyi.mixun.api;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import com.google.common.collect.Lists;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.model.ChatCircle;
import com.ruoyi.mixun.model.ChatCircleOnlineRecords;
import com.ruoyi.mixun.model.ChatCircleUserRecord;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.business.ChatCircleListDto;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.ChatCircleInOutParam;
import com.ruoyi.mixun.vo.business.ChatCirclePageParam;
import com.ruoyi.mixun.vo.business.ChatCircleSaveParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Api(tags = "聊天圈子")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.ChatCircleApi")
@RequestMapping("/mixun/api/chatCircle")
public class ChatCircleApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IChatCircleService chatCircleService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IChatCircleUserRecordService chatCircleUserRecordService;
    @Autowired
    private IUserOnlineService userOnlineService;
    @Autowired
    private IUserinfoService userinfoService;


    @ApiOperation("我的圈子列表")
    @PostMapping("/chatPageMy")
    public Result<List<ChatCircle>> chatPageMy(@RequestHeader Map<String, String> headers,
                                               @RequestBody @Valid ChatCirclePageParam param) {
        log.info("ChatCircleApi.chatPageMy param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        1、根据用户查询圈子列表
        ChatCircle chatCircle = new ChatCircle();
        BeanUtil.copyProperties(param, chatCircle);
        chatCircle.setUid(uidBy);
//        圈子状态 0正常
        chatCircle.setStatus(0);

        List<ChatCircle> page = chatCircleService.getPage(chatCircle, param.getPage(), param.getSize());
        return Result.success(page);
    }


    @ApiOperation("圈子列表")
    @PostMapping("/chatPage")
    public Result<List<ChatCircle>> chatPage(@RequestHeader Map<String, String> headers,
                                             @RequestBody @Valid ChatCirclePageParam param) {
        log.info("ChatCircleApi.chatPage param={}", param);
        Integer page = param.getPage();
        Integer size = param.getSize();
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        查询status为正常 0的圈子
        ChatCircle chatCircle = new ChatCircle();
        BeanUtil.copyProperties(param, chatCircle);
        chatCircle.setStatus(0);
        //1.圈子列表
        List<ChatCircle> list = chatCircleService.getPage(chatCircle, 1, 1000);
//        用户进出圈子记录
        ChatCircleUserRecord chatCircleUserRecord = new ChatCircleUserRecord();
        chatCircleUserRecord.setUid(uidBy);
        List<ChatCircleUserRecord> chatCircleUserRecords = chatCircleUserRecordService.selectChatCircleUserRecordList(chatCircleUserRecord);
        //2.用户圈子id集合
        List<Long> collect = chatCircleUserRecords.stream().map(ChatCircleUserRecord::getCircleId).collect(Collectors.toList());
        setListOrder(collect, list);

        // 根据 page 和 size 算出要取的用户uid集合在缓存中的下标位置
        int start = (page - 1) * size;
        int end = start + size;
        if (end > list.size()) {
            end = list.size();
        }
        log.info("ChatCircleApi.chatPage page:{} size:{} start:{} end:{} list.size():{}", page, size, start, end, list.size());
        if (start >= list.size()) return Result.success(new ArrayList<>());
        return Result.success(list.subList(start, end));
    }

    @ApiOperation("圈子列表V2")
    @PostMapping("/chatPageV2")
    public Result<List<ChatCircleListDto>> chatPageV2(@RequestHeader Map<String, String> headers,
                                                      @RequestBody @Valid ChatCirclePageParam param) {
        log.info("ChatCircleApi.chatPageV2 param={}", param);
        Integer page = param.getPage();
        Integer size = param.getSize();
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
//        查询status为正常 0的圈子
        ChatCircle chatCircle = new ChatCircle();
        BeanUtil.copyProperties(param, chatCircle);
        chatCircle.setStatus(0);
        List<ChatCircle> list = chatCircleService.getPage(chatCircle, 1, 1000);
//        用户进出圈子记录
        ChatCircleUserRecord chatCircleUserRecord = new ChatCircleUserRecord();
        chatCircleUserRecord.setUid(uidBy);
        List<ChatCircleUserRecord> chatCircleUserRecords = chatCircleUserRecordService.selectChatCircleUserRecordList(chatCircleUserRecord);
//        一个用户有多少个圈子  收集id集合
        List<Long> collect = chatCircleUserRecords.stream().map(ChatCircleUserRecord::getCircleId).collect(Collectors.toList());
        setListOrder(collect, list);
        RMap<String, List<String>> map = redissonClient.getMap(RedisKeys.CIRCLE_ID_USER_ID_MAP);

        ArrayList<ChatCircleListDto> dto = Lists.newArrayList();
        for (ChatCircle circle : list) {
            ChatCircleListDto ChatCircleListDto = new ChatCircleListDto();
            String circleId = circle.getId().toString();
//        获取圈子的id
            List<String> uidList = map.get(circleId);
            int circleOnlineCount = 0;
            if (Objects.isNull(uidList)) {
                circleOnlineCount = 0;
            } else {
                // 判断用户是否在线--统计
//                for (String uid : uidList) {
//                    if (userOnlineService.isOnline(uid)) {
//                        circleOnlineCount++;
//                    }
//                }
                circleOnlineCount = uidList.size();
            }
            BeanUtil.copyProperties(circle, ChatCircleListDto);
            ChatCircleListDto.setOnlineCount(circleOnlineCount);
            dto.add(ChatCircleListDto);
        }

        // 根据 page 和 size 算出要取的用户uid集合在缓存中的下标位置
        int start = (page - 1) * size;
        int end = start + size;
        if (end > dto.size()) {
            end = dto.size();
        }
        log.info("ChatCircleApi.chatPage page:{} size:{} start:{} end:{} list.size():{}", page, size, start, end, list.size());
        if (start >= dto.size()) return Result.success(new ArrayList<>());
        return Result.success(dto.subList(start, end));
    }


    public static void setListOrder(List<Long> orderRegulation, List<ChatCircle> targetList) {
        //按照Posts的Id来排序
        Collections.sort(targetList, ((o1, o2) -> {
            int io1 = orderRegulation.indexOf(o1.getId());
            int io2 = orderRegulation.indexOf(o2.getId());

            if (io1 != -1) {
                io1 = targetList.size() - io1;
            }
            if (io2 != -1) {
                io2 = targetList.size() - io2;
            }
            return io2 - io1;
        }));
    }


    @ApiOperation("圈子添加")
    @PostMapping("/save")
    public Result<Void> save(@RequestHeader Map<String, String> headers,
                             @RequestBody @Valid ChatCircleSaveParam param) throws Exception {
        log.info("ChatCircleApi.save param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        Userinfo userinfo = userinfoService.selectByUid(uid);
        if (userinfo.getMemberLevel() < 1) {
            return Result.failure("请先升级会员！");
        }
        ChatCircle chatCircle = new ChatCircle();
        BeanUtil.copyProperties(param, chatCircle);
        chatCircle.setUid(uid);
        chatCircle.setStatus(0);
        chatCircleService.save(chatCircle);
        return Result.success();
    }

    @ApiOperation("圈子进圈出圈~")
    @PostMapping("/inOut")
    public Result<Void> inOut(@RequestHeader Map<String, String> headers,
                              @RequestBody @Valid ChatCircleInOutParam param) {
        log.info("ChatCircleApi.inOut param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
//        通过redis判断用户是否在圈子
        RMap<String, List<String>> map = redissonClient.getMap(RedisKeys.CIRCLE_ID_USER_ID_MAP);
        Integer type = param.getType();
        String circleId = param.getId().toString();
        List<String> list = map.get(circleId);
        if (type == 1) {
            log.info("uid:{}进圈子circleId:{}", uid, circleId);
            if (Objects.isNull(list)) {
                list = Lists.newArrayList();
            }
            if (!list.contains(uid.toString())) {
                list.add(uid.toString());
            }

            //获取当天日期
            String today = DateUtil.format(new Date(), "yyyy-MM-dd");
            RMap<String, Set<String>> cilclreMap = redissonClient.getMap(RedisKeys.CIRCLE_ID_USER_ID_BY_TAG_MAP + today);
            Set<String> uidList = cilclreMap.get(circleId);
            if (Objects.isNull(uidList)) {
                //创建一个set集合
                uidList = new HashSet<>();
            }
            uidList.add(uid.toString());
            cilclreMap.put(circleId, uidList);
            cilclreMap.expire(7, TimeUnit.DAYS);

            log.info("进圈子 list:{}", list);
            //进圈记录
            ChatCircleUserRecord chatCircleUserRecord = new ChatCircleUserRecord();
            chatCircleUserRecord.setUid(uid);
            chatCircleUserRecord.setType(2);
            chatCircleUserRecord.setCircleId(param.getId());
            chatCircleUserRecord.setCreateTime(new Date());
            chatCircleUserRecord.setUpdateTime(new Date());
            chatCircleUserRecordService.save(chatCircleUserRecord);
        } else {
            if (Objects.nonNull(list) && list.contains(uid.toString())) {
                list.remove(uid.toString());
            }
        }
        if (Objects.nonNull(list) && list.size() > 0) {
            map.put(circleId, list);
        } else {
            map.remove(circleId);
        }
        return Result.success();
    }

    @Scheduled(cron = "0 0 0 1 * ?") // 每月午夜清理一次
    public void saveCircleUsers() {
        String today = DateUtil.format(new Date(), "yyyy-MM-dd");
        RMap<String, Set<String>> cilclreMap = redissonClient.getMap(RedisKeys.CIRCLE_ID_USER_ID_BY_TAG_MAP + today);
        Map<String, Set<String>> allMap = cilclreMap.readAllMap();
        for (Map.Entry<String, Set<String>> entry : allMap.entrySet()) {
            String circleId = entry.getKey();
            Set<String> uidList = entry.getValue();
            if (!uidList.isEmpty()) {
                ChatCircleOnlineRecords chatCircleOnlineRecords = new ChatCircleOnlineRecords();
                chatCircleOnlineRecords.setUids(uidList.toString());
                chatCircleOnlineRecords.setType(2);
                chatCircleOnlineRecords.setCircleId(circleId);
            }
        }
    }



    @ApiOperation("附近房间进圈出圈")
    @PostMapping("/inOutNearby")
    public Result<Void> inOutNearby(@RequestHeader Map<String, String> headers,
                                    @RequestBody @Valid ChatCircleInOutParam param) {
        log.info("ChatCircleApi.inOutNearby param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        RMap<String, List<String>> map = redissonClient.getMap(RedisKeys.NEARBY_ID_USER_ID_MAP);
        Integer type = param.getType();
        String circleId = param.getId().toString();
        List<String> list = map.get(circleId);
        if (type == 1) {
            log.info("uid:{}附近房间进圈子circleId:{}", uid, circleId);
            if (Objects.isNull(list)) {
                list = Lists.newArrayList();
            }
            if (!list.contains(uid.toString())) {
                list.add(uid.toString());
            }
            //进圈记录
            ChatCircleUserRecord chatCircleUserRecord = new ChatCircleUserRecord();
            chatCircleUserRecord.setUid(uid);
            chatCircleUserRecord.setType(1);
            chatCircleUserRecord.setCircleId(param.getId());
            chatCircleUserRecord.setCreateTime(new Date());
            chatCircleUserRecord.setUpdateTime(new Date());
            chatCircleUserRecordService.save(chatCircleUserRecord);
        } else {
            log.info("uid:{}附近房间出圈子circleId:{}", uid, circleId);
            if (Objects.nonNull(list) && list.contains(uid.toString())) {
                list.remove(uid.toString());
            }
        }
        if (Objects.nonNull(list) && list.size() > 0) {
            map.put(circleId, list);
        } else {
            map.remove(circleId);
        }
        return Result.success();
    }

}
