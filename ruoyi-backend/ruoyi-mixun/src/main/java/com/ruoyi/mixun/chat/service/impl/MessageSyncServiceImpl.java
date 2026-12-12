package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.MessageSync;
import com.ruoyi.mixun.chat.mapper.MessageSyncMapper;
import com.ruoyi.mixun.chat.service.IMessageSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 用户聊天消息Service业务层处理
 *
 * @author
 * @date 2021-08-11
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.chat.service.impl.MessageSyncServiceImpl")
public class MessageSyncServiceImpl extends ServiceImpl<MessageSyncMapper, MessageSync> implements IMessageSyncService {

    @Autowired
    private MessageSyncMapper messageSyncMapper;

    public MessageSync getByMsgId(String msgId) {
//        根据消息id查询一条消息
        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(MessageSync::getMsgId, msgId);
        return super.getOne(queryWrapper);
    }

    @Override
    public List<MessageSync> getByFromUIdToUidPrivateChat(Long fromId, Long toId) {

        QueryWrapper<MessageSync> wrapper = new QueryWrapper<>();
        wrapper.eq(Objects.nonNull(fromId),"from_uid",fromId);
        wrapper.eq(Objects.nonNull(toId),"to_uid",toId);
        wrapper.eq("chat_type",1);
        wrapper.eq("is_unread",1);
        List<MessageSync> messageSyncs = messageSyncMapper.selectList(wrapper);
        return messageSyncs;
    }


//    public List<MessageSync> getByFromUIdToUidPrivateChat(Long fromId, Long toId) {
//        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
//        queryWrapper.eq(MessageSync::getFromUid, fromId);
//        queryWrapper.eq(MessageSync::getToUid, toId);
//        queryWrapper.eq(MessageSync::getChatType, 1);
//        return super.list(queryWrapper);
//    }

//    public List<MessageSync> getByFromUIdToUidPrivateChat(Long fromId, Long toId) {
//        LambdaQueryWrapper<MessageSync> queryWrapper = Wrappers.lambdaQuery();
//        queryWrapper.eq(MessageSync::getFromUid, fromId);
//        queryWrapper.eq(MessageSync::getToUid, toId);
//        queryWrapper.eq(MessageSync::getChatType, 1);
//        queryWrapper.eq(MessageSync::getIsUnread, 1);
//        return super.list(queryWrapper);
//    }




}
