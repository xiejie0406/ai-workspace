package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.AppStartLog;

import java.util.List;


public interface IAppStartLogService extends IService<AppStartLog> {


    public List<AppStartLog> getList(AppStartLog appStartLog);

    public List<AppStartLog> getPage(AppStartLog appStartLog, Integer page, Integer size, Integer sortType);

    Boolean insert(Long uid, CommonParam commonParam);
}
