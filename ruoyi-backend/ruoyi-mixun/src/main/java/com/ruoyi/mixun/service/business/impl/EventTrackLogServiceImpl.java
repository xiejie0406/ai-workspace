package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.RedisKeys;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.EventTrackLog;
import com.ruoyi.mixun.mapper.EventTrackLogMapper;
import com.ruoyi.mixun.service.business.IEventTrackLogService;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RSet;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.EventTrackLogServiceImpl")
public class EventTrackLogServiceImpl extends ServiceImpl<EventTrackLogMapper, EventTrackLog> implements IEventTrackLogService {

    @Autowired
    private RedissonClient redissonClient;

    @Override
    public List<EventTrackLog> getList(EventTrackLog nearbyTalk) {
        LambdaQueryWrapper<EventTrackLog> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getUid()), EventTrackLog::getUid, nearbyTalk.getUid());
//        queryWrapper.orderByDesc(EventTrackLog::getCreateTime);
        return list(queryWrapper);
    }

    @Override
    public List<EventTrackLog> getPage(EventTrackLog nearbyTalk, Integer page, Integer size, Integer sortType) {
        LambdaQueryChainWrapper<EventTrackLog> like = this.lambdaQuery()
                .eq(Objects.nonNull(nearbyTalk.getUid()), EventTrackLog::getUid, nearbyTalk.getUid());
//        like.orderByDesc(EventTrackLog::getCreateTime);
        return like.page(new Page<>(page, size)).getRecords();
    }

    @Override
    public Boolean insert(Long uid, String pageForm, EventTypeEnum eventTypeEnum, CommonParam commonParam) {


        // TODO 统计用户活跃数
        // 获取当前日期并格式化为Redis的键名
        String todayKey = RedisKeys.ACTIVE_EVERY_DAY + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        // 获取或创建RSet实例并添加用户ID
        RSet<String> set = redissonClient.getSet(todayKey);
        set.add(String.valueOf(uid)); // 如果set不存在，Redisson会自动创建它，并添加userId

//        // 获取明天的零点时间（注意：这里是为了避免在当天零点时任务尚未启动导致的遗漏）
//        ZonedDateTime now = ZonedDateTime.now();
//        ZonedDateTime tomorrowMidnight = now.plusDays(1).truncatedTo(ChronoUnit.DAYS).withHour(0).withMinute(0).withSecond(0).withNano(0);
//
//        // 计算与明天零点的时间差
//        long initialDelay = ChronoUnit.MILLIS.between(now, tomorrowMidnight);
//
//        // 设置定时任务，每天零点执行一次
//        scheduler.scheduleAtFixedRate(new Runnable() {
//            @Override
//            public void run() {
//                // 获取前一天的日期，并删除对应的RSet
//                String yesterdayKey = SET_NAME_PREFIX + LocalDate.now().minusDays(1).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
//                redissonClient.getSet(yesterdayKey).delete();
//            }
//        }, initialDelay, 24, TimeUnit.HOURS); // 每天执行一次

        Integer platType = commonParam.getPlatType();
        if(platType == 4){
            EventTrackLog eventTrackLog = new EventTrackLog();
            eventTrackLog.setEventType(eventTypeEnum.getType());
            eventTrackLog.setEventName(eventTypeEnum.getName());
            eventTrackLog.setPageFrom(pageForm);
            eventTrackLog.setUid(uid);

            eventTrackLog.setAppId(commonParam.getMiniAppId());
            eventTrackLog.setPlatType(commonParam.getPlatType());
            eventTrackLog.setCh(commonParam.getCh());
            eventTrackLog.setVer(commonParam.getVer());
            Integer deviceType = StringUtils.isNotBlank(commonParam.getDeviceType())? Integer.valueOf(commonParam.getDeviceType()) : commonParam.getOs();
            eventTrackLog.setDeviceType(deviceType);
            eventTrackLog.setDeviceId(commonParam.getDeviceId());
            eventTrackLog.setAndroidId(commonParam.getAndroidId());
            eventTrackLog.setImei(commonParam.getImei());
            eventTrackLog.setOaid(commonParam.getOaid());
            eventTrackLog.setMac(commonParam.getMac());
            eventTrackLog.setBrand(commonParam.getBrand());
            eventTrackLog.setModel(commonParam.getModel());
            eventTrackLog.setPkg(commonParam.getPkg());
            eventTrackLog.setModel(commonParam.getModel());
            eventTrackLog.setSmid(commonParam.getSmid());
            eventTrackLog.setIp(commonParam.getIp());
            eventTrackLog.setTime(new Date());
            return super.save(eventTrackLog);
        }
        return false;
    }
}
