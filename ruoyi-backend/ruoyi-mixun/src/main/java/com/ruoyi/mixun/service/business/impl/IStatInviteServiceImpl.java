package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.StatDayUserInvite;
import com.ruoyi.mixun.mapper.StatDayUserInviteMapper;
import com.ruoyi.mixun.service.business.IStatDayUserInviteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.IStatInviteServiceImpl")
public class IStatInviteServiceImpl extends ServiceImpl<StatDayUserInviteMapper, StatDayUserInvite> implements IStatDayUserInviteService {

    @Autowired
    private StatDayUserInviteMapper statDayUserInviteMapper;


    public StatDayUserInvite getOne(StatDayUserInvite qaPaper) {
        LambdaQueryWrapper<StatDayUserInvite> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(StatDayUserInvite::getDate, qaPaper.getDate());
        queryWrapper.eq(StatDayUserInvite::getUid, qaPaper.getUid());
        return super.getOne(queryWrapper);
    }


    public List<StatDayUserInvite> getList(StatDayUserInvite qaPaper) {
        LambdaQueryWrapper<StatDayUserInvite> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(StatDayUserInvite::getUid, qaPaper.getUid());
        return super.list(queryWrapper);
    }
}
