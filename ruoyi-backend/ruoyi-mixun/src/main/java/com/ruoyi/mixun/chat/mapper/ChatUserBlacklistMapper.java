package com.ruoyi.mixun.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.chat.domain.ChatUserBlacklist;

import java.util.List;

/**
 * 聊天用户列表Mapper接口
 *
 * @author ruoyi
 * @date 2023-09-10
 */
public interface ChatUserBlacklistMapper extends BaseMapper<ChatUserBlacklist> {
    /**
     * 查询聊天用户列表
     *
     * @param id 聊天用户列表主键
     * @return 聊天用户列表
     */
    public ChatUserBlacklist selectChatUserBlacklistById(Long id);

    /**
     * 查询聊天用户列表列表
     *
     * @param chatUserList 聊天用户列表
     * @return 聊天用户列表集合
     */
    public List<ChatUserBlacklist> selectChatUserBlacklistList(ChatUserBlacklist chatUserList);

    /**
     * 新增聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    public int insertChatUserBlacklist(ChatUserBlacklist chatUserList);

    /**
     * 修改聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    public int updateChatUserBlacklist(ChatUserBlacklist chatUserList);

    /**
     * 删除聊天用户列表
     *
     * @param id 聊天用户列表主键
     * @return 结果
     */
    public int deleteChatUserBlacklistById(Long id);

    /**
     * 批量删除聊天用户列表
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteChatUserBlacklistByIds(Long[] ids);
}
