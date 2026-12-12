package com.ruoyi.mixun.admin.service.business;

import java.util.List;
import com.ruoyi.mixun.model.EnrollRecord;

/**
 * 任务完成记录Service接口
 *
 * @author ruoyi
 * @date 2023-03-22
 */
public interface IEnrollRecordService
{
    /**
     * 查询任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 任务完成记录
     */
    public EnrollRecord selectEnrollRecordById(Long id);

    /**
     * 查询任务完成记录列表
     *
     * @param enrollRecord 任务完成记录
     * @return 任务完成记录集合
     */
    public List<EnrollRecord> selectEnrollRecordList(EnrollRecord enrollRecord);

    /**
     * 新增任务完成记录
     *
     * @param enrollRecord 任务完成记录
     * @return 结果
     */
    public int insertEnrollRecord(EnrollRecord enrollRecord);

    /**
     * 修改任务完成记录
     *
     * @param enrollRecord 任务完成记录
     * @return 结果
     */
    public int updateEnrollRecord(EnrollRecord enrollRecord);

    /**
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的任务完成记录主键集合
     * @return 结果
     */
    public int deleteEnrollRecordByIds(Long[] ids);

    /**
     * 删除任务完成记录信息
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    public int deleteEnrollRecordById(Long id);
}
