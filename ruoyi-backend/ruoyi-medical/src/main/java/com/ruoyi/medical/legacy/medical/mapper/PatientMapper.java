package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.medical.legacy.model.vo.PatientVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface PatientMapper extends BaseMapper<Patient> {
    IPage<Patient> selectPage(IPage<Patient> p1, @Param("vo") PatientVo patientVo);
    List<Patient> getInfoByUserId(@Param("userId") Long id);
}
