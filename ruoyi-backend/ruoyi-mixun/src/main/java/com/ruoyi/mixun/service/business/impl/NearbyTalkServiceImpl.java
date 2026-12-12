package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.model.Follow;
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.model.NearbyTalkMsg;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.mapper.NearbyTalkMapper;
import com.ruoyi.mixun.mapper.NearbyTalkMsgMapper;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.service.business.IFollowService;
import com.ruoyi.mixun.service.business.INearbyTalkService;
import com.ruoyi.mixun.vo.business.NearbyTalkOtherHomeParam;
import com.ruoyi.mixun.vo.business.NearbyTalkPageParam;
import com.ruoyi.mixun.vo.business.NearbyTalkPageV1Param;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkServiceImpl")
@Slf4j
public class NearbyTalkServiceImpl extends ServiceImpl<NearbyTalkMapper, NearbyTalk> implements INearbyTalkService {


    @Autowired
    private NearbyTalkMsgMapper nearbyTalkMsgMapper;
    @Autowired
    private NearbyTalkMapper nearbyTalkMapper;
    @Autowired
    private UserinfoMapper userinfoMapper;
    @Autowired
    private IFollowService followService;
    @Autowired
    private RedissonClient redissonClient;

    @Override
    public List<NearbyTalk> getList(NearbyTalk nearbyTalk) {
        LambdaQueryWrapper<NearbyTalk> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getUid()), NearbyTalk::getUid, nearbyTalk.getUid());
        queryWrapper.like(StringUtils.isNotBlank(nearbyTalk.getContent()), NearbyTalk::getContent, nearbyTalk.getContent());
        queryWrapper.ge(Objects.nonNull(nearbyTalk.getUnreadNum()), NearbyTalk::getUnreadNum, nearbyTalk.getUnreadNum());
        queryWrapper.orderByDesc(NearbyTalk::getCreateTime);
        return list(queryWrapper);
    }

    @Override
    public List<NearbyTalk> getPage(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList) {
        Double longitude = nearbyTalk.getLongitude();
        Double latitude = nearbyTalk.getLatitude();
        if (Objects.nonNull(longitude) && Objects.nonNull(latitude)) {
            String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + nearbyTalk.getLatitude() + ") )";

            QueryChainWrapper<NearbyTalk> like = this.query()
                    .select("*, " + distanceSort + " as distanceSort")
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                    .in(CollUtil.isNotEmpty(idList), "id", idList)
                    .le(distanceSort, 15000);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
                if (StringUtils.isNotBlank(distanceSort)) {
                    like.orderByDesc(distanceSort);
                }
            }
            return like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
        } else {
            QueryChainWrapper<NearbyTalk> like = this.query()
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                    .in(CollUtil.isNotEmpty(idList), "id", idList);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
            }

            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
            LinkedList<NearbyTalk> linkedRecords = new LinkedList<>(records);
//            TODO 说说搜索框添加可搜索用户
            if (page == 1 && Objects.nonNull(nearbyTalk.getContent()) && !"手机用户".equals(nearbyTalk.getContent()) && !"微信用户".equals(nearbyTalk.getContent())) {
                QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
                UserQueryWrapper
                        .like(Objects.nonNull(nearbyTalk.getContent()), "nickname", nearbyTalk.getContent()).last("LIMIT 5");
                List<Userinfo> userinfos = userinfoMapper.selectList(UserQueryWrapper);
                for (Userinfo userinfo : userinfos) {
                    if (userinfo != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq(Objects.nonNull(userinfo.getUid()), "uid", userinfo.getUid());
//              使用 last 方法添加 LIMIT 子句
                        nearbyTalkWrapper.orderByAsc("id").last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                }
            }

            return records;
//            return like.page(new Page<>(page, size)).getRecords();
        }
    }


    @Override
    public List<NearbyTalk> getPageV2(NearbyTalk nearbyTalk, NearbyTalkPageParam param) {
        Integer page = param.getPage();
        Integer size = param.getSize();
        Integer sortType = param.getSortType();
        List<Long> idList = param.getIdList();

        Double longitude = nearbyTalk.getLongitude();
        Double latitude = nearbyTalk.getLatitude();
        if (Objects.nonNull(longitude) && Objects.nonNull(latitude)) {
            String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + nearbyTalk.getLatitude() + ") )";

            QueryChainWrapper<NearbyTalk> like = this.query()
                    .select("*, " + distanceSort + " as distanceSort")
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                    .in(CollUtil.isNotEmpty(idList), "id", idList)
                    .le(distanceSort, 15000);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
                if (StringUtils.isNotBlank(distanceSort)) {
                    like.orderByDesc(distanceSort);
                }
            }
            return like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
        } else {
            QueryChainWrapper<NearbyTalk> like = this.query()
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                    .in(CollUtil.isNotEmpty(idList), "id", idList);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
            }

            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
            LinkedList<NearbyTalk> linkedRecords = new LinkedList<>(records);
//            TODO 说说搜索框添加可搜索用户
            if (page == 1 && Objects.nonNull(nearbyTalk.getContent()) && !"手机用户".equals(nearbyTalk.getContent()) && !"微信用户".equals(nearbyTalk.getContent())) {
                QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
                UserQueryWrapper
                        .like(Objects.nonNull(nearbyTalk.getContent()), "nickname", nearbyTalk.getContent()).last("LIMIT 5");
                List<Userinfo> userinfos = userinfoMapper.selectList(UserQueryWrapper);
                for (Userinfo userinfo : userinfos) {
                    if (userinfo != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq(Objects.nonNull(userinfo.getUid()), "uid", userinfo.getUid());
//              使用 last 方法添加 LIMIT 子句
                        nearbyTalkWrapper.orderByAsc("id").last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                }
            }
//            if (Objects.nonNull(param.getPhone())) {
//                QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
//                UserQueryWrapper
//                        .like(Objects.nonNull(nearbyTalk.getContent()), "phone", param.getPhone()).last("LIMIT 1");
//                Userinfo userinfobyPhone = userinfoMapper.selectOne(UserQueryWrapper);
//
//                if (userinfobyPhone != null) {
//                    QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
//                    nearbyTalkWrapper.eq(Objects.nonNull(userinfobyPhone.getUid()), "uid", userinfobyPhone.getUid());
////              使用 last 方法添加 LIMIT 子句
//                    nearbyTalkWrapper.last("LIMIT 1");
//                    NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);
//
//                    if (userFirstTalk != null) {
//                        linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
//                        records = linkedRecords;
//                    }
//                }
//            }
//            if (Objects.nonNull(param.getId())) {
//                QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
//                UserQueryWrapper
//                        .like(Objects.nonNull(nearbyTalk.getContent()), "uid", nearbyTalk.getContent()).last("LIMIT 1");
//                Userinfo userinfobyUid = userinfoMapper.selectOne(UserQueryWrapper);
//                if (userinfobyUid != null) {
//                    QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
//                    nearbyTalkWrapper.eq(Objects.nonNull(userinfobyUid.getUid()), "uid", userinfobyUid.getUid());
////              使用 last 方法添加 LIMIT 子句
//                    nearbyTalkWrapper.last("LIMIT 1");
//                    NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);
//
//                    if (userFirstTalk != null) {
//                        linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
//                        records = linkedRecords;
//                    }
//                }
//
//            }
            return records;
//            return like.page(new Page<>(page, size)).getRecords();
        }
    }

    @Override
    public List<NearbyTalk> getPageV3(NearbyTalk nearbyTalk, NearbyTalkPageV1Param param, Long uidBy) {
        Integer page = param.getPage();
        Integer size = param.getSize();
        Integer sortType = param.getSortType();

        Double longitude = nearbyTalk.getLongitude();
        Double latitude = nearbyTalk.getLatitude();
        if (Objects.nonNull(longitude) && Objects.nonNull(latitude)) {
            String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + nearbyTalk.getLatitude() + ") )";

            QueryChainWrapper<NearbyTalk> like = this.query()
                    .select("*, " + distanceSort + " as distanceSort")
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .eq("deleted",0)
                    .le(distanceSort, 15000);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                }
            } else {
//                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
//                like.orderByDesc(timeSort);
//                if (StringUtils.isNotBlank(distanceSort)) {
//                    like.orderByDesc(distanceSort);
//                }
                like.orderByDesc("create_time");
            }
//            return like.page(new Page<>(page, size)).getRecords();
            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
            return records;
        } else {
            QueryChainWrapper<NearbyTalk> like = this.query()
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid()).eq("deleted",0);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                }
            } else {
//                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc("create_time");
            }
            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();


            return records;
        }
    }

    @Override
    public List<NearbyTalk> getPageSearchV2(NearbyTalk nearbyTalk, NearbyTalkPageV1Param param) {
        Integer page = param.getPage();
        Integer size = param.getSize();
        Integer sortType = param.getSortType();

        Double longitude = nearbyTalk.getLongitude();
        Double latitude = nearbyTalk.getLatitude();
        if (Objects.nonNull(longitude) && Objects.nonNull(latitude)) {
            String distanceSort = "ST_Distance_Sphere( point(longitude, latitude), point(" + longitude + ", " + nearbyTalk.getLatitude() + ") )";

            QueryChainWrapper<NearbyTalk> like = this.query()
                    .select("*, " + distanceSort + " as distanceSort")
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                    .le(distanceSort, 15000);

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                    if (StringUtils.isNotBlank(distanceSort)) {
                        like.orderByDesc(distanceSort);
                    }
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
                if (StringUtils.isNotBlank(distanceSort)) {
                    like.orderByDesc(distanceSort);
                }
            }
            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
            LinkedList<NearbyTalk> linkedRecords = new LinkedList<>(records);
            if(page == 1){
                // 使用工具类判断是否是手机号
                if (StringUtils.isNotBlank(nearbyTalk.getContent()) && StringUtils.isNumeric(nearbyTalk.getContent()) && nearbyTalk.getContent().length() == 11) {
                    QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
                    userQueryWrapper.like("phone", nearbyTalk.getContent()).last("LIMIT 1");
                    Userinfo userinfoByPhone = userinfoMapper.selectOne(userQueryWrapper);

                    if (userinfoByPhone != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq("uid", userinfoByPhone.getUid()).last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                } else if (StringUtils.isNotBlank(nearbyTalk.getContent()) && nearbyTalk.getContent().matches(".*[\\w].*")) {
                    QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
                    userQueryWrapper.like("mixun_id", nearbyTalk.getContent()).last("LIMIT 1");
                    Userinfo userinfoByUid = userinfoMapper.selectOne(userQueryWrapper);

                    if (userinfoByUid != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq("uid", userinfoByUid.getUid()).last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                } else if (page == 1 && Objects.nonNull(nearbyTalk.getContent()) && !"手机用户".equals(nearbyTalk.getContent()) && !"微信用户".equals(nearbyTalk.getContent())) {
                    QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
                    UserQueryWrapper
                            .like(Objects.nonNull(nearbyTalk.getContent()), "nickname", nearbyTalk.getContent()).last("LIMIT 5");
                    List<Userinfo> userinfos = userinfoMapper.selectList(UserQueryWrapper);
                    for (Userinfo userinfo : userinfos) {
                        if (userinfo != null) {
                            QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                            nearbyTalkWrapper.eq(Objects.nonNull(userinfo.getUid()), "uid", userinfo.getUid());
//              使用 last 方法添加 LIMIT 子句
                            nearbyTalkWrapper.orderByAsc("id").last("LIMIT 1");
                            NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                            if (userFirstTalk != null) {
                                linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                                records = linkedRecords;
                            }
                        }
                    }
                } else {
                    return records;
                }
            }

            return records;
        } else {
            QueryChainWrapper<NearbyTalk> like = this.query()
                    .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                    .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent());

            if (Objects.nonNull(sortType)) {
                if (sortType.equals(1)) {
                    like.orderByDesc("like_num");
                } else if (sortType.equals(2)) {
                    like.orderByDesc("comment_num");
                }
            } else {
                String timeSort = "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i')";
                like.orderByDesc(timeSort);
            }

            List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
            LinkedList<NearbyTalk> linkedRecords = new LinkedList<>(records);
            if (page == 1){
                //            TODO 说说搜索框添加可搜索用户
                // 使用工具类判断是否是手机号
                if (StringUtils.isNotBlank(nearbyTalk.getContent()) && StringUtils.isNumeric(nearbyTalk.getContent()) && nearbyTalk.getContent().length() == 11) {
                    QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
                    userQueryWrapper.like("phone", nearbyTalk.getContent()).last("LIMIT 1");
                    Userinfo userinfoByPhone = userinfoMapper.selectOne(userQueryWrapper);

                    if (userinfoByPhone != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq("uid", userinfoByPhone.getUid()).last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                } else if (StringUtils.isNotBlank(nearbyTalk.getContent()) && nearbyTalk.getContent().matches(".*[\\w].*")) {
                    QueryWrapper<Userinfo> userQueryWrapper = new QueryWrapper<>();
                    userQueryWrapper.like("mixun_id", nearbyTalk.getContent()).last("LIMIT 1");
                    Userinfo userinfoByUid = userinfoMapper.selectOne(userQueryWrapper);

                    if (userinfoByUid != null) {
                        QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                        nearbyTalkWrapper.eq("uid", userinfoByUid.getUid()).last("LIMIT 1");
                        NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                        if (userFirstTalk != null) {
                            linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                            records = linkedRecords;
                        }
                    }
                } else if (page == 1 && Objects.nonNull(nearbyTalk.getContent()) && !"手机用户".equals(nearbyTalk.getContent()) && !"微信用户".equals(nearbyTalk.getContent())) {
                    QueryWrapper<Userinfo> UserQueryWrapper = new QueryWrapper<>();
                    UserQueryWrapper
                            .like(Objects.nonNull(nearbyTalk.getContent()), "nickname", nearbyTalk.getContent()).last("LIMIT 5");
                    List<Userinfo> userinfos = userinfoMapper.selectList(UserQueryWrapper);
                    for (Userinfo userinfo : userinfos) {
                        if (userinfo != null) {
                            QueryWrapper<NearbyTalk> nearbyTalkWrapper = new QueryWrapper<>();
                            nearbyTalkWrapper.eq(Objects.nonNull(userinfo.getUid()), "uid", userinfo.getUid());
//              使用 last 方法添加 LIMIT 子句
                            nearbyTalkWrapper.orderByAsc("id").last("LIMIT 1");
                            NearbyTalk userFirstTalk = nearbyTalkMapper.selectOne(nearbyTalkWrapper);

                            if (userFirstTalk != null) {
                                linkedRecords.addFirst(userFirstTalk); // 将用户的第一条说说记录添加到结果列表的开头
                                records = linkedRecords;
                            }
                        }
                    }
                } else {
                    return records;
                }
            }

            return records;
        }
    }

    @Override
    public List<NearbyTalk> talkListMyLike(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType) {
        Double longitude = nearbyTalk.getLongitude();
        Double latitude = nearbyTalk.getLatitude();
        Long uid = nearbyTalk.getUid();

        QueryWrapper<NearbyTalkMsg> talkMsgQueryWrapper = new QueryWrapper<NearbyTalkMsg>().eq("related_uid", uid).eq("comment_id", 0);
        List<NearbyTalkMsg> nearbyTalkMsgs = nearbyTalkMsgMapper.selectList(talkMsgQueryWrapper);
        if(nearbyTalkMsgs.isEmpty()){
//            返回空集合
            return new ArrayList<>();
        }
//        log.info("查说说 nearbyTalkMsgMapper.selectList(talkMsgQueryWrapper)= {}", nearbyTalkMsgs);
        // 使用 Stream API 优化提取 talkIds
        List<Long> talkIds = nearbyTalkMsgs.stream()
                .map(NearbyTalkMsg::getTalkId)
                .collect(Collectors.toList());
//        log.info("查说说 nearbyTalkMsgMapper.selectList(talkMsgQueryWrapper)= {}", nearbyTalkMsgs);
        QueryChainWrapper<NearbyTalk> like = this.query()
//                .eq(Objects.nonNull(uid), "uid", uid)
                .in(Objects.nonNull(talkIds), "id", talkIds)
                .eq("deleted",0);

        if (Objects.nonNull(sortType)) {
            if (sortType.equals(1)) {
                like.orderByDesc("like_num");
            } else if (sortType.equals(2)) {
                like.orderByDesc("comment_num");
            }
        } else {
            like.orderByDesc("create_time");
        }
        return like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
    }

    @Override
    public List<NearbyTalk> getPageByUidAndTime(NearbyTalkOtherHomeParam param, Long uidBy) {
        Integer page = param.getPage();
        Integer size = param.getSize();

        QueryChainWrapper<NearbyTalk> like = this.query()
                .eq(Objects.nonNull(uidBy), "uid", uidBy)
                .orderByDesc("create_time");

        List<NearbyTalk> records = like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
        LinkedList<NearbyTalk> linkedRecords = new LinkedList<>(records);
        return records;
    }

    @Override
    public List<NearbyTalk> getPageByTalkType(NearbyTalkOtherHomeParam param, Long uidBy, Integer type) {
        Integer page = param.getPage();
        Integer size = param.getSize();

        QueryChainWrapper<NearbyTalk> like = this.query()
                .eq(Objects.nonNull(uidBy), "uid", uidBy);
        if (type == 1){
            like.isNull("forward_id");
        }else if (type == 2){
            like.isNotNull("forward_id");
        }
        like.orderByDesc("create_time");

        return like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
    }

    @Override
    public List<NearbyTalk> getPageByMsg(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList) {
        return getPageByMsg(nearbyTalk, page, size, sortType, idList, null);
    }

    @Override
    public List<NearbyTalk> getPageByMsg(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList, Long viewerUid) {
        QueryChainWrapper<NearbyTalk> like = this.query()
                .select("*")
                .eq(Objects.nonNull(nearbyTalk.getUid()), "uid", nearbyTalk.getUid())
                .like(StringUtils.isNotBlank(nearbyTalk.getContent()), "content", nearbyTalk.getContent())
                .in(CollUtil.isNotEmpty(idList), "id", idList)
                .orderByDesc("id");

        if (viewerUid != null && CollUtil.isNotEmpty(idList)) {
            for (Long id : idList) {
                NearbyTalkMsg nearbyTalkNew = new NearbyTalkMsg();
                nearbyTalkNew.setUnreadNum(1);
                LambdaQueryWrapper<NearbyTalkMsg> queryWrapper = Wrappers.lambdaQuery();
                queryWrapper.eq(NearbyTalkMsg::getId, id);
                queryWrapper.eq(NearbyTalkMsg::getUid, viewerUid);
                nearbyTalkMsgMapper.update(nearbyTalkNew, queryWrapper);
            }
        }
        return like.orderByDesc("id").page(new Page<>(page, size)).getRecords();
    }

    @Override
    public List<String> getHotSearch() {
        // 使用LambdaQueryWrapper来构建查询条件
        LambdaQueryWrapper<NearbyTalk> nearbyTalkQueryWrapper = new LambdaQueryWrapper<>();
        nearbyTalkQueryWrapper.groupBy(NearbyTalk::getUid)   // 按UID分组
                .orderByDesc(NearbyTalk::getPv)  // 按PV降序排序
                .last("LIMIT 10");  // 限制查询结果为10条

        // 执行查询
        List<NearbyTalk> nearbyTalks = nearbyTalkMapper.selectList(nearbyTalkQueryWrapper);

        List<String> list = nearbyTalks.stream().map(NearbyTalk::getContent).collect(Collectors.toList()); // 使用Stream API优化循环
        return list;

    }
}
