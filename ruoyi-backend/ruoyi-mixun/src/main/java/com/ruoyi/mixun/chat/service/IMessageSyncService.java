package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.domain.MessageSync;

import java.util.List;

/**
 * 用户聊天消息Service接口
 *
 * @author
 * @date 2021-08-11
 */
public interface IMessageSyncService extends IService<MessageSync> {

    public MessageSync getByMsgId(String msgId);

    public List<MessageSync> getByFromUIdToUidPrivateChat(Long fromId, Long toId);
}
