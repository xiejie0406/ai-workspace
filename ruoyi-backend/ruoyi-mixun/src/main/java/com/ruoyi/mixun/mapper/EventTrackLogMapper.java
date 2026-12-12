package com.ruoyi.mixun.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.EventTrackLog;
import com.ruoyi.mixun.model.NearbyTalk;

/**
 * 事件埋点数据Mapper接口
 *
 * @author ruoyi
 * @date 2023-08-06
 */
public interface EventTrackLogMapper extends BaseMapper<EventTrackLog>
{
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
     * 删除事件埋点数据
     *
     * @param id 事件埋点数据主键
     * @return 结果
     */
    public int deleteEventTrackLogById(Long id);

    /**
     * 批量删除事件埋点数据
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteEventTrackLogByIds(Long[] ids);
}
