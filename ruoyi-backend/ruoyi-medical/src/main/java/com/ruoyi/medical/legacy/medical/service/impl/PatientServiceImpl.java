package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.ruoyi.medical.legacy.model.vo.PatientVo;
import com.ruoyi.medical.legacy.medical.mapper.PatientMapper;
import com.ruoyi.medical.legacy.medical.service.PatientService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class PatientServiceImpl extends ServiceImpl<PatientMapper, Patient> implements PatientService {

    @Override
    public IPage<Patient> selectPage(IPage<Patient> p1, PatientVo patientVo) {
        return this.baseMapper.selectPage(p1,patientVo);
    }

    @Override
    public List<Patient> getInfoByUserId(Long id) {
        return this.baseMapper.getInfoByUserId(id);
    }
}
