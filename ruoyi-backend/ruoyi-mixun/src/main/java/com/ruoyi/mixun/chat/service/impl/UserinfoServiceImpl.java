package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.Userinfo;
import com.ruoyi.mixun.chat.mapper.UserinfoMapper;
import com.ruoyi.mixun.chat.service.IUserinfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 个人信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.chat.service.impl.UserinfoServiceImpl")
public class UserinfoServiceImpl extends ServiceImpl<UserinfoMapper, Userinfo> implements IUserinfoService {
    @Autowired
    private UserinfoMapper userinfoMapper;

    @Override
    public Userinfo selectByUid(Long uid) {
        LambdaQueryWrapper<Userinfo> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Userinfo::getUid, uid);
        return getOne(wrapper);
    }

}
