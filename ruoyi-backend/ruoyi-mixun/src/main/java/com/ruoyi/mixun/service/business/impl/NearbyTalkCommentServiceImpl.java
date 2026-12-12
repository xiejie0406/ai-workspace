package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.NearbyTalkComment;
import com.ruoyi.mixun.mapper.NearbyTalkCommentMapper;
import com.ruoyi.mixun.service.business.INearbyTalkCommentService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.NearbyTalkCommentServiceImpl")
public class NearbyTalkCommentServiceImpl extends ServiceImpl<NearbyTalkCommentMapper, NearbyTalkComment> implements INearbyTalkCommentService {

    @Override
    public List<NearbyTalkComment> getList(NearbyTalkComment nearbyTalkComment) {
        LambdaQueryWrapper<NearbyTalkComment> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(nearbyTalkComment.getTalkId()), NearbyTalkComment::getTalkId, nearbyTalkComment.getTalkId());
        queryWrapper.eq(Objects.nonNull(nearbyTalkComment.getUid()), NearbyTalkComment::getUid, nearbyTalkComment.getUid());
        queryWrapper.orderByDesc(NearbyTalkComment::getCreateTime);
        return list(queryWrapper);
    }

    @Override
    public List<NearbyTalkComment> getPage(NearbyTalkComment nearbyTalkComment, Integer page, Integer size) {
//        查自己的评论
        return this.lambdaQuery()
                .eq(Objects.nonNull(nearbyTalkComment.getUid()), NearbyTalkComment::getUid, nearbyTalkComment.getUid())
                .orderByDesc(NearbyTalkComment::getCreateTime)
                .orderByDesc(NearbyTalkComment::getId)
                .page(new Page<>(page, size)).getRecords();

    }

    @Override
    public List<NearbyTalkComment> getCommentPage(Integer page, Integer size) {
//        根据创建时间倒序，分页
        return this.lambdaQuery()

                .orderByDesc(NearbyTalkComment::getCreateTime)
                .orderByDesc(NearbyTalkComment::getId)
                .page(new Page<>(page, size)).getRecords();
    }
}
