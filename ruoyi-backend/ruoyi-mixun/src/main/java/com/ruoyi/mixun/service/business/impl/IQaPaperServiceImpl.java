package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.QaPaper;
import com.ruoyi.mixun.mapper.QaPaperMapper;
import com.ruoyi.mixun.service.business.IQaPaperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.IQaPaperServiceImpl")
public class IQaPaperServiceImpl extends ServiceImpl<QaPaperMapper, QaPaper> implements IQaPaperService {

    @Autowired
    private QaPaperMapper qaPaperMapper;


    public QaPaper getOne(QaPaper qaPaper){
        LambdaQueryWrapper<QaPaper> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaPaper::getUid, qaPaper.getUid());
        queryWrapper.eq(QaPaper::getStatus, qaPaper.getStatus());
        queryWrapper.orderByDesc(QaPaper::getId);
        queryWrapper.last("limit 1");
        return super.getOne(queryWrapper);
    }

}
