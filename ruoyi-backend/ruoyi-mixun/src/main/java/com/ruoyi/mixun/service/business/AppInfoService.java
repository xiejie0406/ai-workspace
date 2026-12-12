package com.ruoyi.mixun.service.business;


import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.AppInfo;

public interface AppInfoService extends IService<AppInfo> {

    Long getAppId(String pkg);

    AppInfo getByPkg(String pkg);

}
