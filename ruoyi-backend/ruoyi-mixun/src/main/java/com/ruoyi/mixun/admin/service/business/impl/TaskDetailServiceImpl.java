package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.ITaskDetailService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.TaskDetail;
import com.ruoyi.mixun.mapper.TaskDetailMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * lyjService业务层处理
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.TaskDetailServiceImpl")
public class TaskDetailServiceImpl implements ITaskDetailService {
    @Autowired
    private TaskDetailMapper taskDetailMapper;

    /**
     * 查询lyj
     *
     * @param id lyj主键
     * @return lyj
     */
    @Override
    public TaskDetail selectTaskDetailById(Long id) {
        return taskDetailMapper.selectTaskDetailById(id);
    }

    /**
     * 查询lyj列表
     *
     * @param taskDetail lyj
     * @return lyj
     */
    @Override
    public List<TaskDetail> selectTaskDetailList(TaskDetail taskDetail) {
        return taskDetailMapper.selectTaskDetailList(taskDetail);
    }

    /**
     * 新增lyj
     *
     * @param taskDetail lyj
     * @return 结果
     */
    @Override
    public int insertTaskDetail(TaskDetail taskDetail) {
//        taskDetail.setCreateTime(DateUtils.getNowDate());
        return taskDetailMapper.insertTaskDetail(taskDetail);
    }

    /**
     * 修改lyj
     *
     * @param taskDetail lyj
     * @return 结果
     */
    @Override
    public int updateTaskDetail(TaskDetail taskDetail) {
//        taskDetail.setUpdateTime(DateUtils.getNowDate());
        return taskDetailMapper.updateTaskDetail(taskDetail);
    }

    /**
     * 批量删除lyj
     *
     * @param ids 需要删除的lyj主键
     * @return 结果
     */
    @Override
    public int deleteTaskDetailByIds(Long[] ids) {
        return taskDetailMapper.deleteTaskDetailByIds(ids);
    }

    /**
     * 删除lyj信息
     *
     * @param id lyj主键
     * @return 结果
     */
    @Override
    public int deleteTaskDetailById(Long id) {
        return taskDetailMapper.deleteTaskDetailById(id);
    }
}
