package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.EnrollRecord;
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
@Repository("com.ruoyi.mixun.mapper.EnrollRecordMapper")
public interface EnrollRecordMapper extends BaseMapper<EnrollRecord> {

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
     * 删除任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    public int deleteEnrollRecordById(Long id);

    /**
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteEnrollRecordByIds(Long[] ids);

}
