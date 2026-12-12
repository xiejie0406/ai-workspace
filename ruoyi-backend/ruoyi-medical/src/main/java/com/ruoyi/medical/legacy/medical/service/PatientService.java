package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.model.vo.PatientVo;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface PatientService extends IService<Patient> {

    IPage<Patient> selectPage(IPage<Patient> p1, PatientVo patientVo);

    List<Patient> getInfoByUserId(Long id);
}
