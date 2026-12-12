package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IEventTrackLogService;
import com.ruoyi.mixun.model.EventTrackLog;
import com.ruoyi.mixun.mapper.EventTrackLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 事件埋点数据Service业务层处理
 *
 * @author ruoyi
 * @date 2023-08-06
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.EventTrackLogServiceImpl")
public class EventTrackLogServiceImpl implements IEventTrackLogService {
    @Autowired
    private EventTrackLogMapper eventTrackLogMapper;

    /**
     * 查询事件埋点数据
     *
     * @param id 事件埋点数据主键
     * @return 事件埋点数据
     */
    @Override
    public EventTrackLog selectEventTrackLogById(Long id) {
        return eventTrackLogMapper.selectEventTrackLogById(id);
    }

    /**
     * 查询事件埋点数据列表
     *
     * @param eventTrackLog 事件埋点数据
     * @return 事件埋点数据
     */
    @Override
    public List<EventTrackLog> selectEventTrackLogList(EventTrackLog eventTrackLog) {
        return eventTrackLogMapper.selectEventTrackLogList(eventTrackLog);
    }

    /**
     * 新增事件埋点数据
     *
     * @param eventTrackLog 事件埋点数据
     * @return 结果
     */
    @Override
    public int insertEventTrackLog(EventTrackLog eventTrackLog) {
        return eventTrackLogMapper.insertEventTrackLog(eventTrackLog);
    }

    /**
     * 修改事件埋点数据
     *
     * @param eventTrackLog 事件埋点数据
     * @return 结果
     */
    @Override
    public int updateEventTrackLog(EventTrackLog eventTrackLog) {
        return eventTrackLogMapper.updateEventTrackLog(eventTrackLog);
    }

    /**
     * 批量删除事件埋点数据
     *
     * @param ids 需要删除的事件埋点数据主键
     * @return 结果
     */
    @Override
    public int deleteEventTrackLogByIds(Long[] ids) {
        return eventTrackLogMapper.deleteEventTrackLogByIds(ids);
    }

    /**
     * 删除事件埋点数据信息
     *
     * @param id 事件埋点数据主键
     * @return 结果
     */
    @Override
    public int deleteEventTrackLogById(Long id) {
        return eventTrackLogMapper.deleteEventTrackLogById(id);
    }
}
