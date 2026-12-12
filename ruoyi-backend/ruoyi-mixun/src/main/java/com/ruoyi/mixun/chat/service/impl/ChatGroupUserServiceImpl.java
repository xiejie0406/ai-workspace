package com.ruoyi.mixun.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.chat.domain.ChatGroupUser;
import com.ruoyi.mixun.chat.mapper.ChatGroupUserMapper;
import com.ruoyi.mixun.chat.service.IChatGroupUserService;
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
@Service("com.ruoyi.mixun.chat.service.impl.ChatGroupUserServiceImpl")
public class ChatGroupUserServiceImpl extends ServiceImpl<ChatGroupUserMapper, ChatGroupUser> implements IChatGroupUserService {

}
