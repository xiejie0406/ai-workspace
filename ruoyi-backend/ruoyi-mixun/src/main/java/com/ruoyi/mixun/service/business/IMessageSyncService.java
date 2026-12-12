package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.MessageSync;
import com.ruoyi.mixun.vo.business.SearchGroupMessagesParam;

import java.util.List;

/**
 * 用户聊天消息Service接口
 *
 * @author meiguang
 * @date 2021-08-11
 */
public interface IMessageSyncService extends IService<MessageSync> {

    public MessageSync getByMsgId(String msgId);

    public List<MessageSync> getPagePrivateChat(MessageSync messageSync, Integer page, Integer size);

    public List<MessageSync> getUnreadPrivateMsgPage(MessageSync messageSync, Integer page, Integer size);

    public List<MessageSync> getPage(MessageSync messageSync, Integer page, Integer size);

    /**
     * 查询用户聊天消息
     *
     * @param id 用户聊天消息ID
     * @return 用户聊天消息
     */
    public MessageSync selectMessageSyncById(Integer id);

    /**
     * 查询用户聊天消息列表
     *
     * @param messageSync 用户聊天消息
     * @return 用户聊天消息集合
     */
    public List<MessageSync> selectMessageSyncList(MessageSync messageSync);


    /**
     * 新增用户聊天消息
     *
     * @param messageSync 用户聊天消息
     * @return 结果
     */
    public int insertMessageSync(MessageSync messageSync);

    /**
     * 修改用户聊天消息
     *
     * @param messageSync 用户聊天消息
     * @return 结果
     */
    public int updateMessageSync(MessageSync messageSync);

    /**
     * 批量删除用户聊天消息
     *
     * @param ids 需要删除的用户聊天消息ID
     * @return 结果
     */
    public int deleteMessageSyncByIds(Integer[] ids);

    /**
     * 删除用户聊天消息信息
     *
     * @param id 用户聊天消息ID
     * @return 结果
     */
    public int deleteMessageSyncById(Integer id);

    String getRongCloud(String rongCloudId);

    int deleteHighMessage(String id);

    List<MessageSync> searchGroupMessages(Long uidBy, SearchGroupMessagesParam param);
}
