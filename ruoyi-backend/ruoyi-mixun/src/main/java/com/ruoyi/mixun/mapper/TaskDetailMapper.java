package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.TaskDetail;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-20
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.TaskDetailMapper")
public interface TaskDetailMapper extends BaseMapper<TaskDetail> {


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
     * 删除lyj
     *
     * @param id lyj主键
     * @return 结果
     */
    public int deleteTaskDetailById(Long id);

    /**
     * 批量删除lyj
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteTaskDetailByIds(Long[] ids);

}
