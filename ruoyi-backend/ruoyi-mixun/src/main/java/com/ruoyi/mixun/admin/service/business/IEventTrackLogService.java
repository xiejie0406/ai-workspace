package com.ruoyi.mixun.admin.service.business;

import com.ruoyi.mixun.model.EventTrackLog;

import java.util.List;

/**
 * 事件埋点数据Service接口
 *
 * @author ruoyi
 * @date 2023-08-06
 */
public interface IEventTrackLogService {
    /**
     * 查询事件埋点数据
     *
     * @param id 事件埋点数据主键
     * @return 事件埋点数据
     */
    public EventTrackLog selectEventTrackLogById(Long id);

    /**
     * 查询事件埋点数据列表
     *
     * @param eventTrackLog 事件埋点数据
     * @return 事件埋点数据集合
     */
    public List<EventTrackLog> selectEventTrackLogList(EventTrackLog eventTrackLog);

    /**
     * 新增事件埋点数据
     *
     * @param eventTrackLog 事件埋点数据
     * @return 结果
     */
    public int insertEventTrackLog(EventTrackLog eventTrackLog);

    /**
     * 修改事件埋点数据
     *
     * @param eventTrackLog 事件埋点数据
     * @return 结果
     */
    public int updateEventTrackLog(EventTrackLog eventTrackLog);

    /**
     * 批量删除事件埋点数据
     *
     * @param ids 需要删除的事件埋点数据主键集合
     * @return 结果
     */
    public int deleteEventTrackLogByIds(Long[] ids);

    /**
     * 删除事件埋点数据信息
     *
     * @param id 事件埋点数据主键
     * @return 结果
     */
    public int deleteEventTrackLogById(Long id);
}
