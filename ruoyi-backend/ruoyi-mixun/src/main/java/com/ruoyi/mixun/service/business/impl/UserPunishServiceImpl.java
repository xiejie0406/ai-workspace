package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.constant.UserPunishType;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserPunish;
import com.ruoyi.mixun.dto.business.UserPunishDTO;
import com.ruoyi.mixun.mapper.UserPunishMapper;
import com.ruoyi.mixun.service.business.UserPunishService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.UserPunishServiceImpl")
@Slf4j
public class UserPunishServiceImpl extends ServiceImpl<UserPunishMapper, UserPunish>
        implements UserPunishService {



    /**
     * 用户是否有处罚记录
     *
     * @param userPunish
     * @return
     */
    @Override
    public UserPunish getRecordByEntity(UserPunish userPunish) {
        LambdaQueryWrapper<UserPunish> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .nested(i -> i.eq(Objects.nonNull(userPunish.getUid()), UserPunish::getUid, userPunish.getUid())
                        .or().eq(StringUtils.isNotBlank(userPunish.getIdCard()), UserPunish::getIdCard, userPunish.getIdCard())
                        .or().eq(StringUtils.isNotBlank(userPunish.getMobile()), UserPunish::getMobile, userPunish.getMobile()))
                .eq(Objects.nonNull(userPunish.getType()), UserPunish::getType, userPunish.getType())
                .le(Objects.nonNull(userPunish.getStartTime()),UserPunish::getStartTime, userPunish.getStartTime())
                .ge(Objects.nonNull(userPunish.getEndTime()),UserPunish::getEndTime, userPunish.getEndTime())
                .orderByDesc(UserPunish::getId)
                .last("LIMIT 1");

        return getOne(queryWrapper, false);
    }


    /**
     * 用户是否有处罚记录
     *
     * @param uid
     * @return
     */
    @Override
    public UserPunishDTO getRecordByUid(Long uid) {
        String now = DateUtil.formatDateTime(new Date());

        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select("type", "end_time", "remark", "reason", "punish_level", "create_time")
                .eq("content", String.valueOf(uid))
                .le("start_time", now)
                .ge("end_time", now)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserPunish adminUserBlacklist = getOne(queryWrapper, false);
        if (adminUserBlacklist == null) {
            return null;
        }
        UserPunishDTO userPunishDTO = convertFor(adminUserBlacklist);
        if (isUnBan(adminUserBlacklist)) {
            return null;
        }
        return userPunishDTO;
    }

    @Override
    public List<UserPunishDTO> getRecordByUids(List<Long> uids) {
        String now = DateUtil.formatDateTime(new Date());
        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select()
                .in("uid", uids)
                .le("start_time", now)
                .ge("end_time", now)
                .last("group by uid");
        List<UserPunish> adminUserBlacklist = list(queryWrapper);
        if (CollectionUtils.isEmpty(adminUserBlacklist)) {
            return Collections.emptyList();
        }
        return adminUserBlacklist.stream().filter(f -> !isUnBan(f)).map(this::convertFor).collect(Collectors.toList());
    }


    /**
     * 是否解绑
     *
     * @param userPunish
     * @return
     */
    private boolean isUnBan(UserPunish userPunish) {
        if (userPunish != null) {
            Date createTime = userPunish.getCreateTime();
            LambdaQueryWrapper<UserPunish> lambda = new QueryWrapper<UserPunish>().lambda();
            lambda.eq(UserPunish::getType, UserPunishType.UNBAN.name())
                    .ge(UserPunish::getCreateTime, createTime)
                    .last("LIMIT 1");
            UserPunish unBanPunish = getOne(lambda);
            log.info("判断是否解除绑定：" + unBanPunish);
            if (unBanPunish != null) {
                return true;
            }
        }
        return false;
    }


    /**
     * 用户是否有登录的处罚记录
     *
     * @param uid
     * @return
     */
    @Override
    public UserPunishDTO getLoginForbiddenRecord(Long uid) {
        String now = DateUtil.formatDateTime(new Date());

        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select("type", "end_time", "remark", "reason", "punish_level", "create_time")
                .eq("content", String.valueOf(uid))
                .eq("type", UserPunishType.LOGIN.name())
                .le("start_time", now)
                .ge("end_time", now)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserPunish adminUserBlacklist = getOne(queryWrapper, false);
        if (adminUserBlacklist == null) {
            return null;
        }
        if (isUnBan(adminUserBlacklist)) {
            return null;
        }
        return convertFor(adminUserBlacklist);
    }

    @Override
    public UserPunishDTO getDeviceForbiddenRecord(String deviceId, String packageName) {
        String now = DateUtil.formatDateTime(new Date());

        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select("type", "end_time", "remark", "reason", "punish_level", "create_time")
                .eq("content", deviceId)
                .eq("type", UserPunishType.DEVICE.name())
                .eq(StringUtils.isNotBlank(packageName), "package_name", packageName)
                .le("start_time", now)
                .ge("end_time", now)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserPunish adminUserBlacklist = getOne(queryWrapper, false);
        if (adminUserBlacklist == null) {
            return null;
        }
        if (isUnBan(adminUserBlacklist)) {
            return null;
        }
        return convertFor(adminUserBlacklist);
    }

    @Override
    public UserPunishDTO getChatForbiddenRecord(Long uid) {
        String now = DateUtil.formatDateTime(new Date());

        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select("type", "end_time", "remark", "reason", "punish_level", "create_time")
                .eq("content", String.valueOf(uid))
                .eq("type", UserPunishType.CHAT.name())
                .le("start_time", now)
                .ge("end_time", now)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserPunish adminUserBlacklist = getOne(queryWrapper, false);
        if (adminUserBlacklist == null) {
            return null;
        }
        if (isUnBan(adminUserBlacklist)) {
            return null;
        }
        return convertFor(adminUserBlacklist);
    }

    @Override
    public UserPunishDTO getWithdrawForbiddenRecord(Long uid) {
        String now = DateUtil.formatDateTime(new Date());

        QueryWrapper<UserPunish> queryWrapper = Wrappers.query();
        queryWrapper
                .select("type", "end_time", "remark", "reason", "punish_level", "create_time")
                .eq("content", String.valueOf(uid))
                .eq("type", UserPunishType.CASH.name())
                .le("start_time", now)
                .ge("end_time", now)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserPunish adminUserBlacklist = getOne(queryWrapper, false);
        if (adminUserBlacklist == null) {
            return null;
        }
        if (isUnBan(adminUserBlacklist)) {
            return null;
        }
        return convertFor(adminUserBlacklist);
    }

    private UserPunishDTO convertFor(UserPunish adminUserBlacklist) {
        if (log.isInfoEnabled()) {
            log.info("beforeConvert >> adminUserBlacklist: {}", adminUserBlacklist);
        }
        UserPunishDTO adminUserBlacklistDTO = new UserPunishDTO();
        adminUserBlacklistDTO.setTitle(getPunishLevelLimitStr(adminUserBlacklist.getPunishLevel()));
        adminUserBlacklistDTO.setPunishLevel(adminUserBlacklist.getPunishLevel());
        adminUserBlacklistDTO.setEndTime(adminUserBlacklist.getEndTime());
        adminUserBlacklistDTO.setReason(adminUserBlacklist.getReason());

        if (log.isInfoEnabled()) {
            log.info("afterConvert adminUserBlacklistDTO: {}", adminUserBlacklistDTO);
        }

        return adminUserBlacklistDTO;
    }

    public String getPunishLevelLimitStr(Integer punishLevel) {
        switch (punishLevel) {
            case 1:
                return "您的账号被限制发送消息60分钟";
            case 2:
                return "您的账号被限制登录6小时";
            case 3:
                return "您的账号被限制登录24小时，限制提现48小时";
            case 4:
                return "您的账号被限制登录";
            default:
                return "您的账号被限制";
        }
    }

    @Override
    public Boolean enableLogin(Long uid) {
        if (null != getLoginForbiddenRecord(uid)) {
            return false;
        }
        return true;
    }

    @Override
    public List<UserPunish> listAllRecordByUid(Long uid) {
        if (uid == null){
            return Collections.emptyList();
        }
        LambdaQueryWrapper<UserPunish> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(UserPunish::getUid, uid);
        return list(queryWrapper);
    }

}
