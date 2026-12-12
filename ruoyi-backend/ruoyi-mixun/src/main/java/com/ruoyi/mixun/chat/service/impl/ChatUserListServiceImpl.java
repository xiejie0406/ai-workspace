package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.ChatUserList;
import com.ruoyi.mixun.chat.mapper.ChatUserListMapper;
import com.ruoyi.mixun.chat.service.IChatUserListService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.chat.service.impl.ChatUserListServiceImpl")
public class ChatUserListServiceImpl extends ServiceImpl<ChatUserListMapper, ChatUserList> implements IChatUserListService {

    @Autowired
    private ChatUserListMapper chatUserListMsgMapper;

    @Override
    public List<ChatUserList> getList(ChatUserList chatUserList) {
        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid());
        queryWrapper.eq(Objects.nonNull(chatUserList.getGroupId()), ChatUserList::getGroupId, chatUserList.getGroupId());
        queryWrapper.eq(Objects.nonNull(chatUserList.getStatus()), ChatUserList::getStatus, chatUserList.getStatus());
        queryWrapper.orderByDesc(ChatUserList::getId);
        return list(queryWrapper);
    }

    @Override
    public List<ChatUserList> getPage(ChatUserList chatUserList, Integer page, Integer size) {
        LambdaQueryWrapper<ChatUserList> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper
                .eq(Objects.nonNull(chatUserList.getUid()), ChatUserList::getUid, chatUserList.getUid())
                .like(Objects.nonNull(chatUserList.getRelatedUid()), ChatUserList::getRelatedUid, chatUserList.getRelatedUid())
                .orderByDesc(ChatUserList::getId);

        return super.page(new Page<>(page, size), queryWrapper).getRecords();
    }


}
