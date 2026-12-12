package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.TaskDetail;

/**
 * lyjService接口
 *
 * @author ruoyi
 * @date 2023-03-22
 */
public interface ITaskDetailService
{
    /**
     * 查询lyj
     *
     * @param id lyj主键
     * @return lyj
     */
    public TaskDetail selectTaskDetailById(Long id);

    /**
     * 查询lyj列表
     *
     * @param taskDetail lyj
     * @return lyj集合
     */
    public List<TaskDetail> selectTaskDetailList(TaskDetail taskDetail);

    /**
     * 新增lyj
     *
     * @param taskDetail lyj
     * @return 结果
     */
    public int insertTaskDetail(TaskDetail taskDetail);

    /**
     * 修改lyj
     *
     * @param taskDetail lyj
     * @return 结果
     */
    public int updateTaskDetail(TaskDetail taskDetail);

    /**
     * 批量删除lyj
     *
     * @param ids 需要删除的lyj主键集合
     * @return 结果
     */
    public int deleteTaskDetailByIds(Long[] ids);

    /**
     * 删除lyj信息
     *
     * @param id lyj主键
     * @return 结果
     */
    public int deleteTaskDetailById(Long id);
}
