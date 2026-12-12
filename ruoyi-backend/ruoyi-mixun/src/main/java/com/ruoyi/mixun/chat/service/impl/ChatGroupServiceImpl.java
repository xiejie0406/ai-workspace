package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.ChatGroup;
import com.ruoyi.mixun.chat.mapper.ChatGroupMapper;
import com.ruoyi.mixun.chat.service.IChatGroupService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.chat.service.impl.ChatGroupServiceImpl")
public class ChatGroupServiceImpl extends ServiceImpl<ChatGroupMapper, ChatGroup> implements IChatGroupService {

}
