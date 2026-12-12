package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.UserComplainInfo;

import java.util.List;

/**
 * 消息通知Service接口
 *
 * @author ruoyi
 * @date 2023-03-24
 */
public interface IMsgNotifyService extends IService<MsgNotify>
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

    public List<MsgNotify> selectMsgNotifyListByUid(Long uid);

    public boolean readAll(Long uid);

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
     * 批量删除消息通知
     *
     * @param ids 需要删除的消息通知主键集合
     * @return 结果
     */
    public int deleteMsgNotifyByIds(Long[] ids);

    /**
     * 删除消息通知信息
     *
     * @param id 消息通知主键
     * @return 结果
     */
    public int deleteMsgNotifyById(Long id);
}
