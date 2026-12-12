package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.ChatUserList;
import com.ruoyi.mixun.mapper.ChatUserListMapper;
import com.ruoyi.mixun.service.business.IChatUserListService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.ChatUserListServiceImpl")
public class ChatUserListServiceImpl extends ServiceImpl<ChatUserListMapper, ChatUserList> implements IChatUserListService {

    @Autowired
    private ChatUserListMapper chatUserListMsgMapper;

    @Override
    public List<ChatUserList> getList(ChatUserList chatUserList) {
        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid());
        queryWrapper.orderByDesc(ChatUserList::getId);
        return list(queryWrapper);
    }

    @Override
    public List<ChatUserList> getPage(ChatUserList chatUserList, Integer page, Integer size) {
        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid())
                .eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid())
                .eq(Objects.nonNull(chatUserList.getStatus()), ChatUserList::getStatus, chatUserList.getStatus())
                .isNull(ChatUserList::getGroupId)
                .orderByDesc(ChatUserList::getUpdateTime);

        return super.page(new Page<>(page, size), queryWrapper).getRecords();
    }

    @Override
    public List<ChatUserList> getPageByAll(ChatUserList chatUserList, Integer page, Integer size) {
        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid())
                .eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid())
                .eq(Objects.nonNull(chatUserList.getStatus()), ChatUserList::getStatus, chatUserList.getStatus())
                .orderByDesc(ChatUserList::getUpdateTime);
        return super.page(new Page<>(page, size), queryWrapper).getRecords();
    }


}
