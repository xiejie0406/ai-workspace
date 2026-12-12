package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.ruoyi.medical.legacy.medical.entity.MedicalRecord;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalRecordQueryVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {

     IPage<MedicalRecord> selectPage(IPage<MedicalRecord> page1, @Param("vo") MedicalRecordQueryVo medicalRecordQueryVo);
}
