package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IEnrollRecordService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.EnrollRecord;
import com.ruoyi.mixun.mapper.EnrollRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 任务完成记录Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.EnrollRecordServiceImpl")
public class EnrollRecordServiceImpl implements IEnrollRecordService {
    @Autowired
    private EnrollRecordMapper enrollRecordMapper;

    /**
     * 查询任务完成记录
     *
     * @param id 任务完成记录主键
     * @return 任务完成记录
     */
    @Override
    public EnrollRecord selectEnrollRecordById(Long id) {
        return enrollRecordMapper.selectEnrollRecordById(id);
    }

    /**
     * 查询任务完成记录列表
     *
     * @param enrollRecord 任务完成记录
     * @return 任务完成记录
     */
    @Override
    public List<EnrollRecord> selectEnrollRecordList(EnrollRecord enrollRecord) {
        return enrollRecordMapper.selectEnrollRecordList(enrollRecord);
    }

    /**
     * 新增任务完成记录
     *
     * @param enrollRecord 任务完成记录
     * @return 结果
     */
    @Override
    public int insertEnrollRecord(EnrollRecord enrollRecord) {
        enrollRecord.setCreateTime(DateUtils.getNowDate());
        return enrollRecordMapper.insertEnrollRecord(enrollRecord);
    }

    /**
     * 修改任务完成记录
     *
     * @param enrollRecord 任务完成记录
     * @return 结果
     */
    @Override
    public int updateEnrollRecord(EnrollRecord enrollRecord) {
        enrollRecord.setUpdateTime(DateUtils.getNowDate());
        return enrollRecordMapper.updateEnrollRecord(enrollRecord);
    }

    /**
     * 批量删除任务完成记录
     *
     * @param ids 需要删除的任务完成记录主键
     * @return 结果
     */
    @Override
    public int deleteEnrollRecordByIds(Long[] ids) {
        return enrollRecordMapper.deleteEnrollRecordByIds(ids);
    }

    /**
     * 删除任务完成记录信息
     *
     * @param id 任务完成记录主键
     * @return 结果
     */
    @Override
    public int deleteEnrollRecordById(Long id) {
        return enrollRecordMapper.deleteEnrollRecordById(id);
    }
}
