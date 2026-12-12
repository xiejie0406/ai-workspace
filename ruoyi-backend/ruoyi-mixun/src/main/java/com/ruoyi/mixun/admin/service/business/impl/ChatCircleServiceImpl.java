package com.ruoyi.mixun.admin.service.business.impl;

import java.util.List;

import com.ruoyi.mixun.admin.service.business.IChatCircleService;
import com.ruoyi.mixun.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.mixun.mapper.ChatCircleMapper;
import com.ruoyi.mixun.model.ChatCircle;

/**
 * 聊天圈子Service业务层处理
 * 
 * @author ruoyi
 * @date 2023-09-12
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.ChatCircleServiceImpl")
public class ChatCircleServiceImpl implements IChatCircleService
{
    @Autowired
    private ChatCircleMapper chatCircleMapper;

    /**
     * 查询聊天圈子
     * 
     * @param id 聊天圈子主键
     * @return 聊天圈子
     */
    @Override
    public ChatCircle selectChatCircleById(Long id)
    {
        return chatCircleMapper.selectChatCircleById(id);
    }

    /**
     * 查询聊天圈子列表
     * 
     * @param chatCircle 聊天圈子
     * @return 聊天圈子
     */
    @Override
    public List<ChatCircle> selectChatCircleList(ChatCircle chatCircle)
    {
        return chatCircleMapper.selectChatCircleList(chatCircle);
    }

    /**
     * 新增聊天圈子
     * 
     * @param chatCircle 聊天圈子
     * @return 结果
     */
    @Override
    public int insertChatCircle(ChatCircle chatCircle)
    {
        chatCircle.setCreateTime(DateUtils.getNowDate());
        return chatCircleMapper.insertChatCircle(chatCircle);
    }

    /**
     * 修改聊天圈子
     * 
     * @param chatCircle 聊天圈子
     * @return 结果
     */
    @Override
    public int updateChatCircle(ChatCircle chatCircle)
    {
        chatCircle.setUpdateTime(DateUtils.getNowDate());
        return chatCircleMapper.updateChatCircle(chatCircle);
    }

    /**
     * 批量删除聊天圈子
     * 
     * @param ids 需要删除的聊天圈子主键
     * @return 结果
     */
    @Override
    public int deleteChatCircleByIds(Long[] ids)
    {
        return chatCircleMapper.deleteChatCircleByIds(ids);
    }

    /**
     * 删除聊天圈子信息
     * 
     * @param id 聊天圈子主键
     * @return 结果
     */
    @Override
    public int deleteChatCircleById(Long id)
    {
        return chatCircleMapper.deleteChatCircleById(id);
    }
}
