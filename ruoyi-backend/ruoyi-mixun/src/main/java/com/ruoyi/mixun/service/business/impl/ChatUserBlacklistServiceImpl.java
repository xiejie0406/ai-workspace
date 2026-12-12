package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.ChatUserBlacklist;
import com.ruoyi.mixun.mapper.ChatUserBlacklistMapper;
import com.ruoyi.mixun.service.business.IChatUserBlacklistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.ChatUserBlacklistServiceImpl")
public class ChatUserBlacklistServiceImpl extends ServiceImpl<ChatUserBlacklistMapper, ChatUserBlacklist> implements IChatUserBlacklistService {

    @Autowired
    private ChatUserBlacklistMapper chatUserListMsgMapper;

    @Override
    public List<ChatUserBlacklist> getList(ChatUserBlacklist chatUserList) {
        LambdaQueryWrapper<ChatUserBlacklist> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(chatUserList.getUid()), ChatUserBlacklist::getUid, chatUserList.getUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserBlacklist::getRelatedUid, chatUserList.getRelatedUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getStatus()), ChatUserBlacklist::getStatus, chatUserList.getStatus());
        queryWrapper.orderByDesc(ChatUserBlacklist::getId);
        return list(queryWrapper);
    }

    @Override
    public List<ChatUserBlacklist> getPage(ChatUserBlacklist chatUserList, Integer page, Integer size) {
        LambdaQueryWrapper<ChatUserBlacklist> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .eq(Objects.nonNull(chatUserList.getUid()), ChatUserBlacklist::getUid, chatUserList.getUid())
                .eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserBlacklist::getRelatedUid, chatUserList.getRelatedUid())
                .eq(Objects.nonNull(chatUserList.getStatus()), ChatUserBlacklist::getStatus, chatUserList.getStatus())
                .orderByDesc(ChatUserBlacklist::getId);

        return super.page(new Page<>(page, size), queryWrapper).getRecords();
    }


}
