package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.ChatGroupNotice;
import com.ruoyi.mixun.model.ChatGroupUser;
import com.ruoyi.mixun.mapper.ChatGroupNoticeMapper;
import com.ruoyi.mixun.mapper.ChatGroupUserMapper;
import com.ruoyi.mixun.service.business.IChatGroupNoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.ChatGroupNoticeServiceImpl")
public class ChatGroupNoticeServiceImpl extends ServiceImpl<ChatGroupNoticeMapper, ChatGroupNotice> implements IChatGroupNoticeService {


    @Autowired
    private ChatGroupUserMapper chatGroupUserMapper;

    @Override
    public boolean JudgmentGroupAuthority(Long uidBy, Long groupId) {
        QueryWrapper<ChatGroupUser> wrapper = new QueryWrapper<>();
        wrapper.eq("uid",uidBy).eq("group_id",groupId);
        ChatGroupUser chatGroupUser = chatGroupUserMapper.selectOne(wrapper);
        if (Objects.nonNull(chatGroupUser)){
            return chatGroupUser.getRole() >= 1;
        }
        return false;
    }
}
