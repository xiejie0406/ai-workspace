package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.domain.ChatUserBlacklist;

import java.util.List;

public interface IChatUserBlacklistService extends IService<ChatUserBlacklist> {

    public List<ChatUserBlacklist> getList(ChatUserBlacklist chatUserList);

    public List<ChatUserBlacklist> getPage(ChatUserBlacklist chatUserList, Integer page, Integer size);
}
