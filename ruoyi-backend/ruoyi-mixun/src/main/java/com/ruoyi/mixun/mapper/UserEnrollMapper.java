package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserEnroll;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author sueyoung
 * @since 2022-09-28
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.UserEnrollMapper")
public interface UserEnrollMapper extends BaseMapper<UserEnroll> {

    /**
     * 查询任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 任务完成记录
     */
    public UserEnroll selectUserEnrollById(Long id);

    /**
     * 查询任务完成记录列表
     *
     * @param userEnroll 任务完成记录
     * @return 任务完成记录集合
     */
    public List<UserEnroll> selectUserEnrollList(UserEnroll userEnroll);

    /**
     * 新增任务完成记录
     *
     * @param userEnroll 任务完成记录
     * @return 结果
     */
    public int insertUserEnroll(UserEnroll userEnroll);

    /**
     * 修改任务完成记录
     *
     * @param userEnroll 任务完成记录
     * @return 结果
     */
    public int updateUserEnroll(UserEnroll userEnroll);

    /**
     * 删除任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    public int deleteUserEnrollById(Long id);

    /**
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserEnrollByIds(Long[] ids);
}
