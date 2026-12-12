package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.NearbyTalkLikeShare;
import com.ruoyi.mixun.dto.NearbyTalkLikeShareReply;
import com.ruoyi.mixun.mapper.NearbyTalkLikeShareMapper;
import com.ruoyi.mixun.service.business.INearbyTalkLikeShareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkLikeShareServiceImpl")
public class NearbyTalkLikeShareServiceImpl extends ServiceImpl<NearbyTalkLikeShareMapper, NearbyTalkLikeShare> implements INearbyTalkLikeShareService {

    @Autowired
    private NearbyTalkLikeShareMapper nearbyTalkLikeShareMapper;
    @Override
    public List<NearbyTalkLikeShare> getList(NearbyTalkLikeShare nearbyTalkLikeShare) {
        LambdaQueryWrapper<NearbyTalkLikeShare> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalkLikeShare.getTalkId()), NearbyTalkLikeShare::getTalkId, nearbyTalkLikeShare.getTalkId());
        queryWrapper.eq(Objects.nonNull(nearbyTalkLikeShare.getCommentId()), NearbyTalkLikeShare::getCommentId, nearbyTalkLikeShare.getCommentId());
        queryWrapper.eq(Objects.nonNull(nearbyTalkLikeShare.getUid()), NearbyTalkLikeShare::getUid, nearbyTalkLikeShare.getUid());
        queryWrapper.eq(Objects.nonNull(nearbyTalkLikeShare.getType()), NearbyTalkLikeShare::getType, nearbyTalkLikeShare.getType());
        return list(queryWrapper);
    }

    @Override
    public List<NearbyTalkLikeShare> getPage(NearbyTalkLikeShare nearbyTalk, Integer page, Integer size) {
        return this.lambdaQuery()
                .eq(Objects.nonNull(nearbyTalk.getUid()), NearbyTalkLikeShare::getUid, nearbyTalk.getUid())
                .orderByDesc(NearbyTalkLikeShare::getCreateTime)
                .page(new Page<>(page, size)).getRecords();

    }

    @Override
    public List<NearbyTalkLikeShareReply> searchName(Long talkId, String name) {
        return nearbyTalkLikeShareMapper.searchName(talkId, name);
    }
}
