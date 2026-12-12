package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.medical.legacy.medical.entity.MedicalRecord;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalRecordQueryVo;
import com.ruoyi.medical.legacy.medical.mapper.MedicalRecordMapper;
import com.ruoyi.medical.legacy.medical.service.IMedicalRecordService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements IMedicalRecordService {

    @Override
    public IPage<MedicalRecord> selectPage(IPage<MedicalRecord> iPage, MedicalRecordQueryVo medicalRecordQueryVo) {
        IPage<MedicalRecord> page = this.baseMapper.selectPage(iPage, medicalRecordQueryVo);
        return page;
    }
}
