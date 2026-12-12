package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.NearbyTalkComment;

import java.util.List;


public interface INearbyTalkCommentService extends IService<NearbyTalkComment> {


    public List<NearbyTalkComment> getList(NearbyTalkComment nearbyTalk);

    public List<NearbyTalkComment> getPage(NearbyTalkComment nearbyTalk, Integer page, Integer size);

    List<NearbyTalkComment> getCommentPage(Integer page, Integer size);
}
