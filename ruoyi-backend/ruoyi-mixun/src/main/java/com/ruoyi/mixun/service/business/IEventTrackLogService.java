package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.constant.EventTypeEnum;
import com.ruoyi.mixun.model.EventTrackLog;

import java.util.List;


public interface IEventTrackLogService extends IService<EventTrackLog> {


    public List<EventTrackLog> getList(EventTrackLog nearbyTalk);

    public List<EventTrackLog> getPage(EventTrackLog nearbyTalk, Integer page, Integer size, Integer sortType);

    Boolean insert(Long uid, String pageForm, EventTypeEnum eventTypeEnum, CommonParam commonParam);
}
