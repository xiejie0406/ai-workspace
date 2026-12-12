package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalkMsg;

import java.util.List;


public interface INearbyTalkMsgService extends IService<NearbyTalkMsg> {


    public List<NearbyTalkMsg> getList(NearbyTalkMsg nearbyTalk);

    public List<NearbyTalkMsg> getPageByMsg(NearbyTalkMsg nearbyTalk, Integer page, Integer size, List<Long> idList);

    List<NearbyTalkMsg> getPageByMsgType(NearbyTalkMsg nearbyTalkMsg, Integer page, Integer size, List<Long> idList);
}
