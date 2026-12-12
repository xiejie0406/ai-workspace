package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.ChatUserList;
import com.ruoyi.mixun.model.NearbyTalkComment;

/**
 * 聊天用户列表Mapper接口
 *
 * @author ruoyi
 * @date 2023-09-10
 */
public interface ChatUserListMapper extends BaseMapper<ChatUserList>
{
    /**
     * 查询聊天用户列表
     *
     * @param id 聊天用户列表主键
     * @return 聊天用户列表
     */
    public ChatUserList selectChatUserListById(Long id);

    /**
     * 查询聊天用户列表列表
     *
     * @param chatUserList 聊天用户列表
     * @return 聊天用户列表集合
     */
    public List<ChatUserList> selectChatUserListList(ChatUserList chatUserList);

    /**
     * 新增聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    public int insertChatUserList(ChatUserList chatUserList);

    /**
     * 修改聊天用户列表
     *
     * @param chatUserList 聊天用户列表
     * @return 结果
     */
    public int updateChatUserList(ChatUserList chatUserList);

    /**
     * 删除聊天用户列表
     *
     * @param id 聊天用户列表主键
     * @return 结果
     */
    public int deleteChatUserListById(Long id);

    /**
     * 批量删除聊天用户列表
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteChatUserListByIds(Long[] ids);
}
