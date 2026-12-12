package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.UserEnroll;

/**
 * 任务完成记录Service接口
 *
 * @author ruoyi
 * @date 2023-03-22
 */
public interface IUserEnrollService
{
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
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的任务完成记录主键集合
     * @return 结果
     */
    public int deleteUserEnrollByIds(Long[] ids);

    /**
     * 删除任务完成记录信息
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    public int deleteUserEnrollById(Long id);
}
