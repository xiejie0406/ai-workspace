package com.ruoyi.mixun.api;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.AdminUserInfoDto;
import com.ruoyi.mixun.dto.business.*;
import com.ruoyi.mixun.mapper.ChatGroupMsgNoticeMapper;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.vo.business.ChatUserPageParam;
import com.ruoyi.mixun.vo.business.UserContactBookParam;
import com.ruoyi.mixun.vo.business.UserContactBookRemarkParam;
import com.ruoyi.mixun.vo.business.UserContactBookSearchParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RMap;
import org.redisson.api.RSet;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.stream.Collectors;

import static com.ruoyi.mixun.common.constant.RedisKeys.FAN_PREFIX;
import static com.ruoyi.mixun.common.constant.RedisKeys.FOLLOW_PREFIX;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@Slf4j
@Api(tags = "联系簿控制器")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.UserContactBookApi")
@RequestMapping("/mixun/api/userContactBook")
public class UserContactBookApi extends BaseApi {

    @Autowired
    private IUserContactBookService userContactBookService;
    @Autowired
    private IUserService userService;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private OssProperties ossProperties;
    @Autowired
    private INearbyTalkService nearbyTalkService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IChatGroupService chatGroupService;
    @Autowired
    private IFollowService followService;
    @Autowired
    private IUserPrivacySettingsService userPrivacySettingsService;
    @Autowired
    private IChatUserListService chatUserListService;
    @Autowired
    private ChatGroupMsgNoticeMapper chatGroupMsgNoticeMapper;


    // 新增或者更新
    @ApiOperation("联系人添加")
    @PostMapping("/add")
    public Result<Void> add(@RequestHeader Map<String, String> headers, @RequestBody UserContactBookParam param) {
        log.info("UserContactBookApi.add param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Long relatedUid = param.getId();
        if (uidBy.equals(relatedUid)) {
            return Result.failure("不能添加自己为联系人");
        }

        QueryWrapper<UserContactBook> contactBookQueryWrapper = new QueryWrapper<>();
        contactBookQueryWrapper.eq("related_uid", relatedUid);
        contactBookQueryWrapper.eq("uid", uidBy);

        UserContactBook one = userContactBookService.getOne(contactBookQueryWrapper);
        if (Objects.nonNull(one)) {
            return Result.failure("联系人已存在");
        }

        UserContactBook userContactBook = new UserContactBook();
        userContactBook.setUid(uidBy);
        userContactBook.setRelatedUid(relatedUid);
        userContactBook.setCreateTime(new Date());
        boolean b = userContactBookService.save(userContactBook);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("添加失败");
        }
    }

    @ApiOperation("根据id 去查询一个联系人")
    @PostMapping("/getById")
    public Result<UserContactBook> getById(@RequestHeader Map<String, String> headers, @RequestBody @Valid UserContactBookParam param) {
        log.info("UserContactBookApi.getById param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uidBy).eq("related_uid", param.getId());
        UserContactBook one = userContactBookService.getOne(bookQueryWrapper);

        return Result.success(one);
    }


    @ApiOperation("表根据id 去删除一个联系人")
    @PostMapping("/removeById")
    public Result<Void> removeById(@RequestHeader Map<String, String> headers, @RequestBody @Valid UserContactBookParam param) {
        log.info("UserContactBookApi.removeById param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        QueryWrapper<UserContactBook> bookQueryWrapper = new QueryWrapper<UserContactBook>().eq("uid", uidBy).eq("related_uid", param.getId());
        boolean b = userContactBookService.remove(bookQueryWrapper);
        if (b) {
            return Result.success();
        } else {
            return Result.failure("联系人已被删除！");
        }
    }

    @ApiOperation("联系人列表查询")
    @PostMapping("/list")
    public Result<List<UserContactBookListReply>> list(@RequestHeader Map<String, String> headers, @RequestBody @Nullable UserContactBookSearchParam param) {
        log.info("UserContactBookApi.list param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));
        Integer page = param.getPage();
        Integer size = param.getSize();
        String name = param.getNickname();

        QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uidBy);
        wrapper.orderByDesc("create_time");
        Page<UserContactBook> bookPage = userContactBookService.page(new Page<>(page, size), wrapper);
        List<UserContactBook> contactBooks = bookPage.getRecords();

        List<UserContactBookListReply> list = Lists.newArrayList();
        for (UserContactBook contactBook : contactBooks) {
            Long relatedUid = contactBook.getRelatedUid();
            UserContactBookListReply reply = new UserContactBookListReply();
            BeanUtil.copyProperties(contactBook, reply);
            Userinfo userinfo = userinfoService.selectByUid(relatedUid);
            if (Objects.nonNull(userinfo)) {
                if (!userinfo.getIcon().startsWith("http"))
                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
            }
            reply.setUserinfo(userinfo);

//           TODO 粉丝数量，待优化
            String key = FAN_PREFIX + relatedUid;
            RSet<Object> set = redissonClient.getSet(key);
            int fanSize = set.size();
            reply.setFans(fanSize);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", relatedUid);
            long count = nearbyTalkService.count(talkQueryWrapper);
            reply.setWorks((int) count);
            list.add(reply);
        }

        if (StringUtils.isNotBlank(name)) {
            list = list.stream()
                    .filter(item ->
                            item.getUserinfo().getNickname().contains(name) ||
                                    (item.getRemarkName() != null &&
                                            !item.getRemarkName().isBlank() &&
                                            item.getRemarkName().contains(name))
                    )
                    .collect(Collectors.toList());
        }
        return Result.success(list);
    }


//    @ApiOperation("联系人优先展示")
//    @PostMapping("/list")
//    public Result<List<UserContactBookListReply>> list(@RequestHeader Map<String, String> headers, @RequestBody @Nullable UserContactBookSearchParam param) {
//        log.info("UserContactBookApi.list param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//        Integer page = param.getPage();
//        Integer size = param.getSize();
//        String name = param.getNickname();
//
//        QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
//        wrapper.eq("uid", uidBy);
//        wrapper.orderByDesc("create_time");
//        Page<UserContactBook> bookPage = userContactBookService.page(new Page<>(page, size), wrapper);
//        List<UserContactBook> contactBooks = bookPage.getRecords();
//
//        List<UserContactBookListReply> list = Lists.newArrayList();
//        for (UserContactBook contactBook : contactBooks) {
//            Long relatedUid = contactBook.getRelatedUid();
//            UserContactBookListReply reply = new UserContactBookListReply();
//            BeanUtil.copyProperties(contactBook, reply);
//            Userinfo userinfo = userinfoService.selectByUid(relatedUid);
//            if (Objects.nonNull(userinfo)) {
//                if (!userinfo.getIcon().startsWith("http"))
//                    userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//            }
//            reply.setUserinfo(userinfo);
//
////           TODO 粉丝数量，待优化
//            String key = FAN_PREFIX + relatedUid;
//            RSet<Object> set = redissonClient.getSet(key);
//            int fanSize = set.size();
//            reply.setFans(fanSize);
//
//            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
//            talkQueryWrapper.eq("uid", relatedUid);
//            long count = nearbyTalkService.count(talkQueryWrapper);
//            reply.setWorks((int) count);
//            list.add(reply);
//        }
//
//        if (StringUtils.isNotBlank(name)) {
//            list = list.stream()
//                    .filter(item ->
//                            item.getUserinfo().getNickname().contains(name) ||
//                                    (item.getRemarkName() != null &&
//                                            !item.getRemarkName().isBlank() &&
//                                            item.getRemarkName().contains(name))
//                    )
//                    .collect(Collectors.toList());
//        }
//        return Result.success(list);
//    }


    @ApiOperation("通讯录备注")
    @PostMapping("/addressBookRemarks")
    public Result<Void> addressBookRemarks(@RequestHeader Map<String, String> headers,
                                           @RequestBody @Valid UserContactBookRemarkParam param) {
        log.info("UserContactBookApi.addressBookRemarks param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        wrapper.eq("related_uid", param.getId());
        UserContactBook contactBook = userContactBookService.getOne(wrapper);
        if (Objects.nonNull(contactBook)) {
            String remarkName = param.getRemarkName();
            String remark = param.getRemark();
            String phone = param.getPhone();
            if (StringUtils.isNotBlank(remarkName)) {
                contactBook.setRemarkName(remarkName);
            }
            if (StringUtils.isNotBlank(remark)) {
                contactBook.setRemark(remark);
            }
            if (StringUtils.isNotBlank(phone)) {
                contactBook.setPhone(phone);
            }
            contactBook.setUpdateTime(new Date());
            boolean b = userContactBookService.updateById(contactBook);
            if (b) {
                return Result.success();
            } else {
                return Result.failure("修改失败");
            }
        } else {
            return Result.failure("联系人不存在");
        }
    }


    @ApiOperation("私信前10 +通讯录列表")
    @PostMapping("/frequentContactList")
    public Result<Void> frequentContactList(@RequestHeader Map<String, String> headers,
                                            @RequestBody @Valid UserContactBookSearchParam param) {
        log.info("UserContactBookApi.addressBookRemarks param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));

        List<FrequentContactReply> frequentContactReplies = new ArrayList<>();
        QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        List<UserContactBook> list = userContactBookService.page(new Page<>(param.getPage(), param.getSize()), wrapper).getRecords();
        if (Objects.nonNull(list)) {
            for (UserContactBook userContactBook : list) {
                FrequentContactReply frequentContactReply = new FrequentContactReply();

                Long relatedUid = userContactBook.getRelatedUid();
                QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", relatedUid);
                Userinfo userinfo = userinfoService.getOne(userQueryWrapper);
                if (Objects.nonNull(userinfo)) {
                    frequentContactReply.setUserinfo(userinfo);
                }

                String key = FOLLOW_PREFIX + relatedUid;
                RSet<Object> set = redissonClient.getSet(key);
                int size = set.size();
                frequentContactReply.setFans(size);

                QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
                talkQueryWrapper.eq("uid", relatedUid);
                long count = nearbyTalkService.count(talkQueryWrapper);
                frequentContactReply.setWorks((int) count);
                frequentContactReplies.add(frequentContactReply);
            }
        }
        LinkedList<FrequentContactReply> chatUserLists = new LinkedList<>(frequentContactReplies);
        ChatUserList chatUserList = new ChatUserList();
        chatUserList.setUid(uid);
        chatUserList.setStatus(0);
        List<ChatUserList> listByChatUser = chatUserListService.getPage(chatUserList, 1, 10);
        for (ChatUserList userList : listByChatUser) {
            Long relatedUid = userList.getRelatedUid();
            FrequentContactReply frequentContactReply = new FrequentContactReply();

            QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<Userinfo>().eq("uid", relatedUid);
            Userinfo userinfo = userinfoService.getOne(userQueryWrapper);
            if (Objects.nonNull(userinfo)) {
                frequentContactReply.setUserinfo(userinfo);
            }

            String key = FOLLOW_PREFIX + relatedUid;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            frequentContactReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", relatedUid);
            long count = nearbyTalkService.count(talkQueryWrapper);
            frequentContactReply.setWorks((int) count);
            chatUserLists.addFirst(frequentContactReply);
        }

        return Result.success();
    }


    @ApiOperation("搜索联系人+群聊")
    @PostMapping("/searchContactList")
    public Result<List<SearchContactReply>> searchContactList(@RequestHeader Map<String, String> headers,
                                                              @RequestBody @Nullable UserContactBookSearchParam param) {
        log.info("UserContactBookApi.searchContactList param={}", param);
        Long uid = userService.getUidByToken(getToken(headers));
        String nickname = param.getNickname();
        Integer page1 = param.getPage();
        Integer size1 = param.getSize();
        ArrayList<Userinfo> userinfoDb = new ArrayList<>();
        ArrayList<ChatGroup> chatGroupDb = new ArrayList<>();

        // 使用工具类判断是否是手机号
        if (StringUtils.isNotBlank(nickname) && StringUtils.isNumeric(nickname) && nickname.length() == 11) {
            QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
            userQueryWrapper.eq("phone", nickname).eq("status", 0).last("LIMIT 1");
            Userinfo userinfoByPhone = userinfoService.getOne(userQueryWrapper);
            if (userinfoByPhone != null) {
                Long byPhoneUid = userinfoByPhone.getUid();
                QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", byPhoneUid);
                UserPrivacySettings userPrivacySettingsDb = userPrivacySettingsService.getOne(settingsQueryWrapper);
                if (Objects.nonNull(userPrivacySettingsDb)) {
                    if (userPrivacySettingsDb.getPhoneFind() != 1) {
                        userinfoDb.add(userinfoByPhone); // 将用户的第一条说说记录添加到结果列表的开头
                    }
                }
            }
        } else if (StringUtils.isNotBlank(nickname) && nickname.matches(".*[\\w].*")) {
            QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
            userQueryWrapper.eq("mixun_id", nickname).eq("status", 0).last("LIMIT 1");
            Userinfo userinfoByUid = userinfoService.getOne(userQueryWrapper);
            if (userinfoByUid != null) {
                Long byPhoneUid = userinfoByUid.getUid();
                QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", byPhoneUid);
                UserPrivacySettings userPrivacySettingsDb = userPrivacySettingsService.getOne(settingsQueryWrapper);
                if (Objects.nonNull(userPrivacySettingsDb)) {
                    if (userPrivacySettingsDb.getMixunIdFind() != 1 || userPrivacySettingsDb.getNicknameFind() != 1) {
                        userinfoDb.add(userinfoByUid); // 将用户的第一条说说记录添加到结果列表的开头
                    }
                }
            }

            QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
//            UserQueryWrapper
//                    .like(Objects.nonNull(nickname), "nickname", nickname).eq("status", 0).last("LIMIT 10");
            UserQueryWrapper
                    .like(Objects.nonNull(nickname), "nickname", nickname).eq("status", 0);
            List<Userinfo> userinfos = userinfoService.page(new Page<>(page1, size1), UserQueryWrapper).getRecords();
            if (Objects.nonNull(userinfos)) {
                for (Userinfo userinfo : userinfos) {
                    if (userinfo != null) {
                        Long byPhoneUid = userinfo.getUid();
                        QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", byPhoneUid);
                        UserPrivacySettings userPrivacySettingsDb = userPrivacySettingsService.getOne(settingsQueryWrapper);
                        if (Objects.nonNull(userPrivacySettingsDb)) {
                            if (userPrivacySettingsDb.getNicknameFind() != 1) {
                                userinfoDb.add(userinfo);
                            }
                        }
                    }
                }
            }
//            TODO 群号待优化
            ChatGroup chatGroup = chatGroupService.getById(nickname);
            if (chatGroup != null) {
                chatGroupDb.add(chatGroup); // 将用户的第一条说说记录添加到结果列表的开头
            }

        } else if (Objects.nonNull(nickname) && !"手机用户".equals(nickname) && !"微信用户".equals(nickname)) {
            QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
            UserQueryWrapper
                    .like(Objects.nonNull(nickname), "nickname", nickname).eq("status", 0);
            List<Userinfo> userinfos = userinfoService.page(new Page<>(page1, size1), UserQueryWrapper).getRecords();

            QueryWrapper<ChatGroup> chatGroupQueryWrapper = new QueryWrapper<>();
            chatGroupQueryWrapper.like("group_name", nickname).eq("status", 0);
            List<ChatGroup> chatGroups = chatGroupService.page(new Page<>(page1, size1), chatGroupQueryWrapper).getRecords();

            for (Userinfo userinfo : userinfos) {
                if (userinfo != null) {
                    Long byPhoneUid = userinfo.getUid();
                    QueryWrapper<UserPrivacySettings> settingsQueryWrapper = new QueryWrapper<UserPrivacySettings>().eq("uid", byPhoneUid);
                    UserPrivacySettings userPrivacySettingsDb = userPrivacySettingsService.getOne(settingsQueryWrapper);
                    if (Objects.nonNull(userPrivacySettingsDb)) {
                        if (userPrivacySettingsDb.getMixunIdFind() != 1 || userPrivacySettingsDb.getNicknameFind() != 1) {
                            userinfoDb.add(userinfo);
                        }
                    }
                }
            }
            for (ChatGroup chatGroup : chatGroups) {
                if (chatGroup != null) {
                    chatGroupDb.add(chatGroup); // 将用户的第一条说说记录添加到结果列表的开头
                }
            }
        }
        List<SearchContactReply> searchContactReplies = new ArrayList<>();

        for (Userinfo userinfo : userinfoDb) {
            SearchContactReply searchContactReply = new SearchContactReply();
            searchContactReply.setUserinfo(userinfo);

            QueryWrapper<UserContactBook> wrapper = new QueryWrapper<>();
            wrapper.eq("uid", uid);
            Long userinfoUid = userinfo.getUid();
            wrapper.eq("related_uid", userinfoUid);
            UserContactBook contactBook = userContactBookService.getOne(wrapper);
            if (Objects.nonNull(contactBook)) {
                searchContactReply.setIsFriend(true);
            } else {
                searchContactReply.setIsFriend(false);
            }

            QueryWrapper<Follow> followWrapper = new QueryWrapper<Follow>().eq("user_id", uid).eq("follow_user_id", userinfoUid);
            Follow follow = followService.getOne(followWrapper);
            if (Objects.nonNull(follow)) {
                searchContactReply.setIsAttention(true);
            } else {
                searchContactReply.setIsAttention(false);
            }


            String key = FOLLOW_PREFIX + userinfoUid;
            RSet<Object> set = redissonClient.getSet(key);
            int size = set.size();
            searchContactReply.setFans(size);

            QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<>();
            talkQueryWrapper.eq("uid", userinfoUid);
            long count = nearbyTalkService.count(talkQueryWrapper);
            searchContactReply.setWorks((int) count);
            searchContactReplies.add(searchContactReply);
        }
        for (ChatGroup chatGroup : chatGroupDb) {
            RMap<String, List<Object>> map = redissonClient.getMap(RedisKeys.GROUP_ID_USER_ID_MAP);
            List<Object> uidList = map.get(chatGroup.getId().toString());
            if (Objects.nonNull(uidList)) {
                SearchContactReply searchContactReply = new SearchContactReply();

                Userinfo userinfo = new Userinfo();
                userinfo.setUid(chatGroup.getId());
                userinfo.setNickname(chatGroup.getGroupName());
                userinfo.setIcon(chatGroup.getIcon());
                searchContactReply.setUserinfo(userinfo);
                if (Objects.nonNull(uidList)) {
                    int size = uidList.size();
                    searchContactReply.setGroupSize(size);
                }
                boolean contains = uidList.contains(uid);
                if (contains) {
                    searchContactReply.setGroupStatus(2);
                } else {
                    searchContactReply.setGroupStatus(1);

                    Long chatGroupId = chatGroup.getId();
                    QueryWrapper<ChatGroupMsgNotice> chatGroupNoticeQueryWrapper = new QueryWrapper<ChatGroupMsgNotice>().eq("related_uid", uid).eq("group_id", chatGroupId).eq("notice_type", 1);
                    ChatGroupMsgNotice chatGroupMsgNotice = chatGroupMsgNoticeMapper.selectOne(chatGroupNoticeQueryWrapper);
                    if (Objects.nonNull(chatGroupMsgNotice)) {
                        searchContactReply.setGroupStatus(3);
                    }
                }
                searchContactReplies.add(searchContactReply);
            }
        }
        return Result.success(searchContactReplies);
    }


    @ApiOperation("不给谁看用户列表")
    @PostMapping("/noShowUserList")
    public Result<List<AdminUserInfoDto>> noShowUserList(@RequestHeader Map<String, String> headers,
                                                    @RequestBody @Valid ChatUserPageParam param) {
        log.info("NearbyTalkApi.noShowUserList param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        // 查询最后一次设置的屏蔽用户
        List<AdminUserInfoDto> userInfoDtos = new ArrayList<>();
        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<NearbyTalk>()
                .eq("uid", uidBy)
                .isNotNull("not_anyone_see")
                .orderByDesc("create_time").last("limit 1");
        NearbyTalk one = nearbyTalkService.getOne(talkQueryWrapper);

        log.info("one={}", one);
        List<Long> longList;
        if (Objects.nonNull(one)) {
            String anyoneSee = one.getNotAnyoneSee();
            String[] split = anyoneSee.split(","); // 将字符串按逗号分割为String数组
            // 使用Stream API将String[]转换为List<Long>
            longList = Arrays.stream(split)
                    .map(Long::valueOf)  // 将每个String转换为Long
                    .collect(Collectors.toList()); // 收集到List中
            userInfoDtos = userinfoService.selectNameIcon(longList);
            //优先展示通讯录备注
            userInfoDtos.forEach(userInfoDto -> {
                QueryWrapper<UserContactBook> contactBookQueryWrapper = new QueryWrapper<>();
                contactBookQueryWrapper.eq("uid", uidBy);
                contactBookQueryWrapper.eq("related_uid", userInfoDto.getUid());
                UserContactBook contactBook = userContactBookService.getOne(contactBookQueryWrapper);
                if (Objects.nonNull(contactBook)) {
                    if (Objects.nonNull(contactBook.getRemarkName())) {
                        userInfoDto.setNickname(contactBook.getRemarkName());
                    }
                }

            });
        } else {
            longList = new ArrayList<>();
        }
        LambdaQueryWrapper<UserContactBook> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.eq(UserContactBook::getUid, uidBy);
        List<UserContactBook> list = userContactBookService.page(new Page<>(param.getPage(), param.getSize()), lambdaQueryWrapper).getRecords();
        log.info("list={}", list);
        if (!list.isEmpty()) {
            List<Long> uidList;
            if (!longList.isEmpty()) {
                // 提取 list 中的 uid，且 uid 不在 longSet 中
                uidList = list.stream()
                        .filter(userContactBook -> !longList.contains(userContactBook.getRelatedUid()))
                        .map(UserContactBook::getRelatedUid)
                        .collect(Collectors.toList());
                log.info("uidList={}", uidList);
            }else {
                uidList = list.stream()
                        .map(UserContactBook::getRelatedUid)
                        .collect(Collectors.toList());
            }
            if (!uidList.isEmpty()) {
                List<AdminUserInfoDto> InfoDtosBYPhone = userinfoService.selectNameIcon(uidList);
                log.info("InfoDtosBYPhone={}", InfoDtosBYPhone);
                // 优先展示通讯录备注
                InfoDtosBYPhone.forEach(userInfoDto -> {
                    UserContactBook userContactBook = list.stream().filter(userContactBook1 -> userContactBook1.getRelatedUid().equals(userInfoDto.getUid())).findFirst().get();
                    log.info("通讯录 userContactBook={}", userContactBook);
                    if (Objects.nonNull(userContactBook.getRemarkName())) {
                        userInfoDto.setNickname(userContactBook.getRemarkName());
                    }
                });
                userInfoDtos.addAll(InfoDtosBYPhone);
            }
        }
        return Result.success(userInfoDtos);
    }


    @ApiOperation("部分可见用户列表")
    @PostMapping("/visibleUserList")
    public Result<List<AdminUserInfoDto>> visibleUserList(@RequestHeader Map<String, String> headers,
                                                     @RequestBody @Valid ChatUserPageParam param) {
        log.info("NearbyTalkApi.noShowUserList param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uidBy = userService.getUidByToken(getToken(headers));

        // 查询最后一次设置的屏蔽用户
        List<AdminUserInfoDto> userInfoDtos = new ArrayList<>();
        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<NearbyTalk>()
                .eq("uid", uidBy)
                .isNotNull("anyone_see")
                .orderByDesc("create_time").last("limit 1");
        NearbyTalk one = nearbyTalkService.getOne(talkQueryWrapper);

        log.info("one={}", one);
        List<Long> longList;
        if (Objects.nonNull(one)) {
            String anyoneSee = one.getAnyoneSee();
            String[] split = anyoneSee.split(","); // 将字符串按逗号分割为String数组
            // 使用Stream API将String[]转换为List<Long>
            longList = Arrays.stream(split)
                    .map(Long::valueOf)  // 将每个String转换为Long
                    .collect(Collectors.toList()); // 收集到List中
            userInfoDtos = userinfoService.selectNameIcon(longList);

            //优先展示通讯录备注
            userInfoDtos.forEach(userInfoDto -> {
                QueryWrapper<UserContactBook> contactBookQueryWrapper = new QueryWrapper<>();
                contactBookQueryWrapper.eq("uid", uidBy);
                contactBookQueryWrapper.eq("related_uid", userInfoDto.getUid());
                UserContactBook contactBook = userContactBookService.getOne(contactBookQueryWrapper);
                if (Objects.nonNull(contactBook)) {
                    if (Objects.nonNull(contactBook.getRemarkName())) {
                        userInfoDto.setNickname(contactBook.getRemarkName());
                    }
                }
            });
        } else {
            longList = new ArrayList<>();
        }
        LambdaQueryWrapper<UserContactBook> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.eq(UserContactBook::getUid, uidBy);
        List<UserContactBook> list = userContactBookService.page(new Page<>(param.getPage(), param.getSize()), lambdaQueryWrapper).getRecords();
        log.info("list={}", list);
        if (!list.isEmpty()) {
            List<Long> uidList;
            if (!longList.isEmpty()) {
                // 提取 list 中的 uid，且 uid 不在 longSet 中
                uidList = list.stream()
                        .filter(userContactBook -> !longList.contains(userContactBook.getRelatedUid()))
                        .map(UserContactBook::getRelatedUid)
                        .collect(Collectors.toList());
                log.info("uidList={}", uidList);
            }else {
                uidList = list.stream()
                        .map(UserContactBook::getRelatedUid)
                        .collect(Collectors.toList());
            }
            if (!uidList.isEmpty()) {
                List<AdminUserInfoDto> InfoDtosBYPhone = userinfoService.selectNameIcon(uidList);
                log.info("InfoDtosBYPhone={}", InfoDtosBYPhone);
                // 优先展示通讯录备注
                InfoDtosBYPhone.forEach(userInfoDto -> {
                    UserContactBook userContactBook = list.stream().filter(userContactBook1 -> userContactBook1.getRelatedUid().equals(userInfoDto.getUid())).findFirst().get();
                    log.info("通讯录 userContactBook={}", userContactBook);
                    if (Objects.nonNull(userContactBook.getRemarkName())) {
                        userInfoDto.setNickname(userContactBook.getRemarkName());
                    }
                });
                userInfoDtos.addAll(InfoDtosBYPhone);
            }
        }
        return Result.success(userInfoDtos);
    }


//    @ApiOperation("部分可见用户列表")
//    @PostMapping("/visibleUserList")
//    public Result<List<ChatUserListReply>> visibleUserList(@RequestHeader Map<String, String> headers,
//                                                           @RequestBody @Valid ChatUserPageParam param) {
//        log.info("NearbyTalkApi.visibleUserList param={}", param);
//        CommonParam commonParam = getCommonParam(headers);
//        Long uidBy = userService.getUidByToken(getToken(headers));
//
//        ChatUserList chatUserList = new ChatUserList();
//        BeanUtil.copyProperties(param, chatUserList);
//        chatUserList.setUid(uidBy);
////        是否删除 1是0否
//        chatUserList.setStatus(0);
//
//        List<ChatUserList> list = chatUserListService.getPage(chatUserList, param.getPage(), param.getSize());
//        log.info("NearbyTalkApi.list List<ChatUserList> ={}", list);
//        List<ChatUserListReply> chatUserListReplies = Lists.newArrayList();
//        LinkedList<ChatUserList> chatUserLists = new LinkedList<>(list);
//
//        QueryWrapper<NearbyTalk> talkQueryWrapper = new QueryWrapper<NearbyTalk>().eq("uid", uidBy).isNotNull("anyone_see").orderByDesc("create_time").last("limit 1");
//        NearbyTalk one = nearbyTalkService.getOne(talkQueryWrapper);
//        if (Objects.nonNull(one)) {
//            String AnyoneSee = one.getAnyoneSee();
//            String[] split = AnyoneSee.split(",");
//
//            QueryWrapper<ChatUserList> listQueryWrapper = new QueryWrapper<ChatUserList>().eq("uid", uidBy).in("related_uid", split);
//            List<ChatUserList> listQuery = chatUserListService.list(listQueryWrapper);
//            log.info("NearbyTalkApi.listQuery List<ChatUserList> ={}", listQuery);
//            Set<Long> relatedUidSet = listQuery.stream()
//                    .map(ChatUserList::getRelatedUid)
//                    .collect(Collectors.toSet());
//
//            LinkedList<ChatUserList> sortedChatUserLists = new LinkedList<>();
//            for (ChatUserList userList : chatUserLists) {
//                if (relatedUidSet.contains(userList.getRelatedUid())) {
//                    sortedChatUserLists.addFirst(userList);
//                } else {
//                    sortedChatUserLists.addLast(userList);
//                }
//            }
//            chatUserLists = sortedChatUserLists;
//        }
//        log.info("NearbyTalkApi.chatUserLists ={}", chatUserLists);
//        List<ChatUserListReply> replyList = chatUserLists.stream()
//                .map(userList -> {
//                    ChatUserListReply chatUserListReply = new ChatUserListReply();
//                    BeanUtil.copyProperties(userList, chatUserListReply);
//
//                    Long relatedUid = userList.getRelatedUid();
//                    Userinfo userinfo = userinfoService.selectByUid(relatedUid);
//                    if (userinfo != null) {
//                        if (!userinfo.getIcon().startsWith("http")) {
//                            userinfo.setIcon(ossProperties.getImgDomain() + userinfo.getIcon());
//                        }
//                        chatUserListReply.setUserinfo(userinfo);
//                    }
//
//                    return chatUserListReply;
//                }).collect(Collectors.toList());
//
//        return Result.success(replyList);
//    }
}

