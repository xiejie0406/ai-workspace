package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IMsgNotifyService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.mapper.MsgNotifyMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 消息通知Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-24
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.MsgNotifyServiceImpl")
public class MsgNotifyServiceImpl implements IMsgNotifyService {
    @Autowired
    private MsgNotifyMapper msgNotifyMapper;

    /**
     * 查询消息通知
     *
     * @param id 消息通知主键
     * @return 消息通知
     */
    @Override
    public MsgNotify selectMsgNotifyById(Long id) {
        return msgNotifyMapper.selectMsgNotifyById(id);
    }

    /**
     * 查询消息通知列表
     *
     * @param msgNotify 消息通知
     * @return 消息通知
     */
    @Override
    public List<MsgNotify> selectMsgNotifyList(MsgNotify msgNotify) {
        return msgNotifyMapper.selectMsgNotifyList(msgNotify);
    }

    /**
     * 新增消息通知
     *
     * @param msgNotify 消息通知
     * @return 结果
     */
    @Override
    public int insertMsgNotify(MsgNotify msgNotify) {
        msgNotify.setCreateTime(DateUtils.getNowDate());
        return msgNotifyMapper.insertMsgNotify(msgNotify);
    }

    /**
     * 修改消息通知
     *
     * @param msgNotify 消息通知
     * @return 结果
     */
    @Override
    public int updateMsgNotify(MsgNotify msgNotify) {
        return msgNotifyMapper.updateMsgNotify(msgNotify);
    }

    /**
     * 批量删除消息通知
     *
     * @param ids 需要删除的消息通知主键
     * @return 结果
     */
    @Override
    public int deleteMsgNotifyByIds(Long[] ids) {
        return msgNotifyMapper.deleteMsgNotifyByIds(ids);
    }

    /**
     * 删除消息通知信息
     *
     * @param id 消息通知主键
     * @return 结果
     */
    @Override
    public int deleteMsgNotifyById(Long id) {
        return msgNotifyMapper.deleteMsgNotifyById(id);
    }
}
