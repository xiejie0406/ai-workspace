package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IChatUserListService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.ChatUserList;
import com.ruoyi.mixun.mapper.ChatUserListMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 聊天用户列表Service业务层处理
 *
 * @author ruoyi
 * @date 2023-09-10
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.ChatUserListServiceImpl")
public class ChatUserListServiceImpl implements IChatUserListService {
    @Autowired
    private ChatUserListMapper chatUserListMapper;

    /**
     * 查询聊天用户列表
     *
     * @param id 聊天用户列表主键
     * @return 聊天用户列表
     */
    @Override
    public ChatUserList selectChatUserListById(Long id) {
        return chatUserListMapper.selectChatUserListById(id);
    }

    /**
     * 查询聊天用户列表列表
     *
     * @param chatUserList 聊天用户列表
     * @return 聊天用户列表
     */
    @Override
    public List<ChatUserList> selectChatUserListList(ChatUserList chatUserList) {
        return chatUserListMapper.selectChatUserListList(chatUserList);
    }

    /**
     * 新增聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    @Override
    public int insertChatUserList(ChatUserList chatUserList) {
        chatUserList.setCreateTime(DateUtils.getNowDate());
        return chatUserListMapper.insertChatUserList(chatUserList);
    }

    /**
     * 修改聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    @Override
    public int updateChatUserList(ChatUserList chatUserList) {
        chatUserList.setUpdateTime(DateUtils.getNowDate());
        return chatUserListMapper.updateChatUserList(chatUserList);
    }

    /**
     * 批量删除聊天用户列表
     *
     * @param ids 需要删除的聊天用户列表主键
     * @return 结果
     */
    @Override
    public int deleteChatUserListByIds(Long[] ids) {
        return chatUserListMapper.deleteChatUserListByIds(ids);
    }

    /**
     * 删除聊天用户列表信息
     *
     * @param id 聊天用户列表主键
     * @return 结果
     */
    @Override
    public int deleteChatUserListById(Long id) {
        return chatUserListMapper.deleteChatUserListById(id);
    }
}
