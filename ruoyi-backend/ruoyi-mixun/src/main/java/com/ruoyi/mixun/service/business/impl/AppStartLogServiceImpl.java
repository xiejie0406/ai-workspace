package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.AppStartLog;
import com.ruoyi.mixun.mapper.AppStartLogMapper;
import com.ruoyi.mixun.service.business.IAppStartLogService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.AppStartLogServiceImpl")
public class AppStartLogServiceImpl extends ServiceImpl<AppStartLogMapper, AppStartLog> implements IAppStartLogService {

    @Override
    public List<AppStartLog> getList(AppStartLog nearbyTalk) {
        LambdaQueryWrapper<AppStartLog> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getUid()), AppStartLog::getUid, nearbyTalk.getUid());
        queryWrapper.eq(Objects.nonNull(nearbyTalk.getMac()), AppStartLog::getMac, nearbyTalk.getMac());
        return list(queryWrapper);
    }

    @Override
    public List<AppStartLog> getPage(AppStartLog nearbyTalk, Integer page, Integer size, Integer sortType) {
        LambdaQueryChainWrapper<AppStartLog> like = this.lambdaQuery()
                .eq(Objects.nonNull(nearbyTalk.getUid()), AppStartLog::getUid, nearbyTalk.getUid());
//        like.orderByDesc(AppStartLog::getCreateTime);
        return like.page(new Page<>(page, size)).getRecords();
    }

    @Override
    public Boolean insert(Long uid, CommonParam commonParam) {
        Integer platType = commonParam.getPlatType();
        if (platType == 4) {
            AppStartLog eventTrackLog = new AppStartLog();
            eventTrackLog.setUid(uid);

            eventTrackLog.setAppId(commonParam.getMiniAppId());
            eventTrackLog.setPlatType(commonParam.getPlatType());
            eventTrackLog.setCh(commonParam.getCh());
            eventTrackLog.setVer(commonParam.getVer());
            String deviceType = commonParam.getDeviceType();
            if (StringUtils.isNotBlank(deviceType)) {
                eventTrackLog.setDeviceType(Integer.valueOf(deviceType));
            }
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
