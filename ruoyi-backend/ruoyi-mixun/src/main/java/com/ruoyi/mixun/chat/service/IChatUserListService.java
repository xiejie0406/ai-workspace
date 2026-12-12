package com.ruoyi.mixun.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.chat.domain.ChatUserList;

import java.util.List;

public interface IChatUserListService extends IService<ChatUserList> {

    public List<ChatUserList> getList(ChatUserList chatUserList);

    public List<ChatUserList> getPage(ChatUserList chatUserList, Integer page, Integer size);
}
