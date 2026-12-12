package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.TaskDetail;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
public interface TaskDetailDao extends IService<TaskDetail> {

    /**
     * 获得签到列表
     *
     * @return
     */
    List<TaskDetail> getEnrollList();

    /**
     * 通过天数获得签到任务
     *
     * @param day
     * @return
     */
    TaskDetail getEnrollByDay(int day, Integer type);

    public TaskDetail getEnrollReach(int day, Integer type);
}
