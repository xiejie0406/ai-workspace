package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.MessageSync;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Date;
import java.util.List;

/**
 * 用户聊天消息Mapper接口
 *
 * @author meiguang
 * @date 2021-08-11
 */
public interface MessageSyncMapper extends BaseMapper<MessageSync> {

    @Select("/* FORCE_MASTER */SELECT COUNT(*) FROM w_chat_message_1 WHERE msg_id=#{messageId} AND msg_type = #{msgType}")
    Integer countMessageByMsgIdAndMsgType(@Param("messageId") String messageId, @Param("msgType") Integer msgType);

    @Select("/* FORCE_MASTER */SELECT COUNT(*) FROM w_chat_message_1 WHERE rongcloud_msg_id=#{rongcloudMsgId} AND op_type=3 AND minutes=#{minutes} AND msg_type = #{msgType}")
    Integer countMessageByRcMsgIdAndMinutesAndMsgType(@Param("rongcloudMsgId") String rongcloudMsgId, @Param("minutes") Integer minutes, @Param("msgType") Integer msgType);

    @Select("/* FORCE_MASTER */SELECT COUNT(*) FROM w_chat_message_1 WHERE rongcloud_msg_id=#{rongcloudMsgId} AND op_type=3 AND msg_time BETWEEN #{startMsgTime} AND #{endMsgTime} AND msg_type = #{msgType}")
    Integer countMessageByRcMsgIdAndTimeRangeAndMsgType(@Param("rongcloudMsgId") String rongcloudMsgId, @Param("startMsgTime") String startMsgTime, @Param("endMsgTime") String endMsgTime, @Param("msgType") Integer msgType);

    @Select("/* FORCE_MASTER */SELECT * FROM w_chat_message_1 WHERE rongcloud_msg_id=#{rongcloudMsgId} AND op_type=4 AND msg_type = #{msgType} LIMIT 1")
    MessageSync getChatHangupMessage(@Param("rongcloudMsgId") String rongcloudMsgId, @Param("msgType") Integer msgType);

    @Select("/* FORCE_MASTER */SELECT * FROM w_chat_message_1 WHERE rongcloud_msg_id=#{rongcloudMsgId} AND op_type=#{opType} AND msg_type = #{msgType} order by id desc LIMIT 1")
    MessageSync getChatMessageLast(@Param("rongcloudMsgId") String rongcloudMsgId, @Param("msgType") Integer msgType, @Param("opType") Integer opType);

    @Select("/* FORCE_MASTER */SELECT * FROM w_chat_message_1 WHERE from_uid=#{fromUid} order by id desc LIMIT 1")
    MessageSync getChatMessageLastByFromId(@Param("fromUid") Long fromUid);

    @Select("/* FORCE_MASTER */SELECT * FROM w_chat_message_1 WHERE rongcloud_msg_id=#{rongcloudMsgId} order by create_time desc LIMIT 1")
    MessageSync getMessageLast(@Param("rongcloudMsgId") String rongcloudMsgId);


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
     * @param messageSync1 用户聊天消息
     * @return 用户聊天消息集合
     */
    public List<MessageSync> selectMessageSyncList(MessageSync messageSync1);


    /**
     * 新增用户聊天消息
     *
     * @param messageSync1 用户聊天消息
     * @return 结果
     */
    public int insertMessageSync(MessageSync messageSync1);

    /**
     * 修改用户聊天消息
     *
     * @param messageSync1 用户聊天消息
     * @return 结果
     */
    public int updateMessageSync(MessageSync messageSync1);

    /**
     * 删除用户聊天消息
     *
     * @param id 用户聊天消息ID
     * @return 结果
     */
    public int deleteMessageSyncById(Integer id);

    public int deleteMessageSyncByEntity(MessageSync messageSync1);

    /**
     * 批量删除用户聊天消息
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteMessageSyncByIds(Integer[] ids);

}
