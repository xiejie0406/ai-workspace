package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.MedicalRecord;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalRecordQueryVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface IMedicalRecordService extends IService<MedicalRecord> {
    IPage<MedicalRecord> selectPage(IPage<MedicalRecord> iPage, MedicalRecordQueryVo medicalRecordQueryVo);

}
