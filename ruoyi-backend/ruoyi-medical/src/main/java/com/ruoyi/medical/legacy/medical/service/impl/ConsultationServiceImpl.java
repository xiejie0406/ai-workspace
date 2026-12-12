package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.ruoyi.medical.legacy.medical.entity.Consultation;
import com.ruoyi.medical.legacy.medical.entity.vo.ConsultationVo;
import com.ruoyi.medical.legacy.medical.mapper.ConsultationMapper;
import com.ruoyi.medical.legacy.medical.service.ConsultationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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
public class ConsultationServiceImpl extends ServiceImpl<ConsultationMapper, Consultation> implements ConsultationService {

    @Override
    public IPage<Consultation> selectPage(IPage<Consultation> p1, ConsultationVo consultationVo) {
        return this.baseMapper.selectPage(p1,consultationVo);
    }
}
