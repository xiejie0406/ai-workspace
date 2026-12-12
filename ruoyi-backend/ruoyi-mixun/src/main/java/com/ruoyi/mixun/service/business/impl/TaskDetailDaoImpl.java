package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.TaskDetail;
import com.ruoyi.mixun.mapper.TaskDetailMapper;
import com.ruoyi.mixun.service.business.TaskDetailDao;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.TaskDetailDaoImpl")
public class TaskDetailDaoImpl extends ServiceImpl<TaskDetailMapper, TaskDetail> implements TaskDetailDao {

    private final Integer ENROLL_TYPE = 0;

    @Override
    public List<TaskDetail> getEnrollList() {
//  type 0-每日签到 1-充值
        return this.lambdaQuery().eq(TaskDetail::getType, ENROLL_TYPE).orderByAsc(TaskDetail::getDay).list();
    }

    @Override
    public TaskDetail getEnrollByDay(int day, Integer type) {
        return this.lambdaQuery().eq(TaskDetail::getType, type).eq(TaskDetail::getDay, day).one();
    }

    @Override
    public TaskDetail getEnrollReach(int day, Integer type) {
//        0签到 day签到天数
        return this.lambdaQuery()
                .eq(TaskDetail::getType, type)
                .le(TaskDetail::getDay, day)
                .orderByDesc(TaskDetail::getDay)
                .last("limit 1")
                .one();
    }
}
