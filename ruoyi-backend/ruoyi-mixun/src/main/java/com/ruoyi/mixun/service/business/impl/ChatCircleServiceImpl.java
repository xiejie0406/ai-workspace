package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.model.ChatCircle;
import com.ruoyi.mixun.mapper.ChatCircleMapper;
import com.ruoyi.mixun.service.business.IChatCircleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.ChatCircleServiceImpl")
public class ChatCircleServiceImpl extends ServiceImpl<ChatCircleMapper, ChatCircle> implements IChatCircleService {

    @Autowired
    private ChatCircleMapper chatCircleMapper;

    @Override
    public List<ChatCircle> getList(ChatCircle chatCircle) {

        LambdaQueryWrapper<ChatCircle> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(chatCircle.getUid()), ChatCircle::getUid, chatCircle.getUid());
        queryWrapper.like(StringUtils.isNotBlank(chatCircle.getName()), ChatCircle::getName, chatCircle.getName());
        queryWrapper.orderByDesc(ChatCircle::getId);
        return list(queryWrapper);
    }

    @Override
    public List<ChatCircle> getPage(ChatCircle chatCircle, Integer page, Integer size) {
        LambdaQueryWrapper<ChatCircle> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .eq(Objects.nonNull(chatCircle.getUid()), ChatCircle::getUid, chatCircle.getUid())
                .eq(Objects.nonNull(chatCircle.getStatus()), ChatCircle::getStatus, chatCircle.getStatus())
                .and(StringUtils.isNotBlank(chatCircle.getName()) || StringUtils.isNotBlank(chatCircle.getDescription()), i->{
                    i.like(StringUtils.isNotBlank(chatCircle.getName()), ChatCircle::getName, chatCircle.getName()).or()
                            .like(StringUtils.isNotBlank(chatCircle.getDescription()), ChatCircle::getDescription, chatCircle.getDescription());
                })
//                .like(StringUtils.isNotBlank(chatCircle.getName()), ChatCircle::getName, chatCircle.getName())
                .orderByDesc(ChatCircle::getId);
        return super.page(new Page<>(page, size), queryWrapper).getRecords();
    }


}
