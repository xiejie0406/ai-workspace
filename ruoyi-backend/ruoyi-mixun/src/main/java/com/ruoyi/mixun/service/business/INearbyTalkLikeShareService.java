package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import com.ruoyi.mixun.dto.NearbyTalkLikeShareReply;

import java.util.List;


public interface INearbyTalkLikeShareService extends IService<NearbyTalkLikeShare> {


    public List<NearbyTalkLikeShare> getList(NearbyTalkLikeShare nearbyTalk);

    public List<NearbyTalkLikeShare> getPage(NearbyTalkLikeShare nearbyTalk, Integer page, Integer size);

    List<NearbyTalkLikeShareReply> searchName(Long talkId, String name);
}
