package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.GroupMessageSync;
import com.ruoyi.mixun.chat.mapper.GroupMessageSyncMapper;
import com.ruoyi.mixun.chat.service.IGroupMessageSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


@com.ruoyi.mixun.integration.MixunEnabled


@Service("com.ruoyi.mixun.chat.service.impl.GroupMessageSyncServiceImpl")
public class GroupMessageSyncServiceImpl extends ServiceImpl<GroupMessageSyncMapper, GroupMessageSync> implements IGroupMessageSyncService {

    @Autowired
    private GroupMessageSyncMapper groupMessageSyncMapper;

}
