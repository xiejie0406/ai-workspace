package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.ChatCircle;

/**
 * 聊天圈子Service接口
 * 
 * @author ruoyi
 * @date 2023-09-12
 */
public interface IChatCircleService 
{
    /**
     * 查询聊天圈子
     * 
     * @param id 聊天圈子主键
     * @return 聊天圈子
     */
    public ChatCircle selectChatCircleById(Long id);

    /**
     * 查询聊天圈子列表
     * 
     * @param chatCircle 聊天圈子
     * @return 聊天圈子集合
     */
    public List<ChatCircle> selectChatCircleList(ChatCircle chatCircle);

    /**
     * 新增聊天圈子
     * 
     * @param chatCircle 聊天圈子
     * @return 结果
     */
    public int insertChatCircle(ChatCircle chatCircle);

    /**
     * 修改聊天圈子
     * 
     * @param chatCircle 聊天圈子
     * @return 结果
     */
    public int updateChatCircle(ChatCircle chatCircle);

    /**
     * 批量删除聊天圈子
     * 
     * @param ids 需要删除的聊天圈子主键集合
     * @return 结果
     */
    public int deleteChatCircleByIds(Long[] ids);

    /**
     * 删除聊天圈子信息
     * 
     * @param id 聊天圈子主键
     * @return 结果
     */
    public int deleteChatCircleById(Long id);
}
