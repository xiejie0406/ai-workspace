package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.ChatCircleUserRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查看用户Service接口
 *
 * @author ruoyi
 * @date 2022-11-23
 */
public interface IChatCircleUserRecordService extends IService<ChatCircleUserRecord> {


    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    public ChatCircleUserRecord selectChatCircleUserRecordByBId(Long bId);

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
     * 批量删除查看用户
     *
     * @param bIds 需要删除的查看用户主键集合
     * @return 结果
     */
    public int deleteChatCircleUserRecordByBIds(Long[] bIds);

    /**
     * 删除查看用户信息
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    public int deleteChatCircleUserRecordByBId(Long bId);

    int BuyNumber(Map<String, Object> info);

    List selectOpenid(Map<String, Object> info);

    int insertbind(HashMap<String, Object> bind);

    List selectbind(HashMap<String, Object> bind);

    List<Map> selectUserbybuy(String openid);

    List<Map> selectbuy();

    int updatebuystatus(HashMap<String, Object> bind);
}
