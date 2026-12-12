package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalk;
import com.ruoyi.mixun.vo.business.NearbyTalkOtherHomeParam;
import com.ruoyi.mixun.vo.business.NearbyTalkPageParam;
import com.ruoyi.mixun.vo.business.NearbyTalkPageV1Param;

import java.util.List;


public interface INearbyTalkService extends IService<NearbyTalk> {


    public List<NearbyTalk> getList(NearbyTalk nearbyTalk);

    public List<NearbyTalk> getPage(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList);

    public List<NearbyTalk> getPageByMsg(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList);

    List<NearbyTalk> getPageByMsg(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType, List<Long> idList, Long viewerUid);

    List<String> getHotSearch();

    List<NearbyTalk> getPageV2(NearbyTalk nearbyTalk, NearbyTalkPageParam param);

    List<NearbyTalk> getPageV3(NearbyTalk nearbyTalk, NearbyTalkPageV1Param param,Long uidBy);

    List<NearbyTalk> getPageSearchV2(NearbyTalk nearbyTalk, NearbyTalkPageV1Param param);

    List<NearbyTalk> talkListMyLike(NearbyTalk nearbyTalk, Integer page, Integer size, Integer sortType);

    List<NearbyTalk> getPageByUidAndTime(NearbyTalkOtherHomeParam param, Long uidBy);

    List<NearbyTalk> getPageByTalkType(NearbyTalkOtherHomeParam param, Long uidBy, Integer type);
}
