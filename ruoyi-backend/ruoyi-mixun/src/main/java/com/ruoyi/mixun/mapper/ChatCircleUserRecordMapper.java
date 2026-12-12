package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.ChatCircleUserRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查看用户Mapper接口
 *
 * @author ruoyi
 * @date 2022-11-23
 */
public interface ChatCircleUserRecordMapper extends BaseMapper<ChatCircleUserRecord>
{
    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    public ChatCircleUserRecord selectChatCircleUserRecordById(Long bId);

    /**
     * 查询查看用户列表
     *
     * @param chatCircleUserRecord 查看用户
     * @return 查看用户集合
     */
    public List<ChatCircleUserRecord> selectChatCircleUserRecordList(ChatCircleUserRecord chatCircleUserRecord);

    /**
     * 新增查看用户
     *
     * @param chatCircleUserRecord 查看用户
     * @return 结果
     */
    public int insertChatCircleUserRecord(ChatCircleUserRecord chatCircleUserRecord);

    /**
     * 修改查看用户
     *
     * @param chatCircleUserRecord 查看用户
     * @return 结果
     */
    public int updateChatCircleUserRecord(ChatCircleUserRecord chatCircleUserRecord);

    /**
     * 删除查看用户
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    public int deleteChatCircleUserRecordById(Long bId);

    /**
     * 批量删除查看用户
     *
     * @param bIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteChatCircleUserRecordByIds(Long[] bIds);

    int BuyNumber(Map<String, Object> info);

    List selectOpenid(Map<String, Object> info);

    int insertbind(HashMap<String, Object> bind);

    List selectbind(HashMap<String, Object> bind);

    List<Map> selectUserbybuy(String openid);

    List<Map> selectbuy();

    int updatebuystatus(HashMap<String, Object> bind);
}
