package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.UserComplainInfo;

/**
 * 消息通知Mapper接口
 *
 * @author ruoyi
 * @date 2023-03-24
 */
public interface MsgNotifyMapper extends BaseMapper<MsgNotify>
{
    /**
     * 查询消息通知
     *
     * @param id 消息通知主键
     * @return 消息通知
     */
    public MsgNotify selectMsgNotifyById(Long id);

    /**
     * 查询消息通知列表
     *
     * @param msgNotify 消息通知
     * @return 消息通知集合
     */
    public List<MsgNotify> selectMsgNotifyList(MsgNotify msgNotify);

    /**
     * 新增消息通知
     *
     * @param msgNotify 消息通知
     * @return 结果
     */
    public int insertMsgNotify(MsgNotify msgNotify);

    /**
     * 修改消息通知
     *
     * @param msgNotify 消息通知
     * @return 结果
     */
    public int updateMsgNotify(MsgNotify msgNotify);

    /**
     * 删除消息通知
     *
     * @param id 消息通知主键
     * @return 结果
     */
    public int deleteMsgNotifyById(Long id);

    /**
     * 批量删除消息通知
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteMsgNotifyByIds(Long[] ids);
}
