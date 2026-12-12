package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatUserList;

import java.util.List;

public interface IChatUserListService extends IService<ChatUserList> {

    public List<ChatUserList> getList(ChatUserList chatUserList);

    public List<ChatUserList> getPage(ChatUserList chatUserList, Integer page, Integer size);

    List<ChatUserList> getPageByAll(ChatUserList chatUserList, Integer page, Integer size);
}
