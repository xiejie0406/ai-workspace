package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.AppInfo;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.AppInfoMapper;
import com.ruoyi.mixun.service.business.AppInfoService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.AppInfoServiceImpl")
@Slf4j
public class AppInfoServiceImpl extends ServiceImpl<AppInfoMapper, AppInfo> implements AppInfoService {
    @Override
    public Long getAppId(String pkg) {
        if (StringUtils.isBlank(pkg)) {
            // 空包名返回默认App
            return 1L;
        }

        QueryWrapper<AppInfo> queryWrapper = Wrappers.query();
        queryWrapper
                .select("id")
                .eq("pkg", pkg);
        AppInfo appInfo = getOne(queryWrapper, false);
        if (appInfo == null) {
            throw new CustomException("App不存在");
        }
        return appInfo.getId();
    }

    @Override
    public AppInfo getByPkg(String pkg) {
        QueryWrapper<AppInfo> queryWrapper = Wrappers.query();
        if (StringUtils.isBlank(pkg)) {
            queryWrapper.eq("id", 1);
        } else {
            queryWrapper.eq("pkg", pkg);
        }
        AppInfo appInfo = getOne(queryWrapper, false);
        if (appInfo == null) {
            throw new CustomException("App不存在");
        }
        return appInfo;
    }
}
