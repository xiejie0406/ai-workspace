package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.Hospitalization;
import com.ruoyi.medical.legacy.medical.entity.vo.HospitalizationVo;
import com.ruoyi.medical.legacy.medical.mapper.HospitalizationMapper;
import com.ruoyi.medical.legacy.medical.service.HospitalizationService;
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
public class HospitalizationServiceImpl extends ServiceImpl<HospitalizationMapper, Hospitalization> implements HospitalizationService {

    @Override
    public IPage<Hospitalization> selectPage(IPage<Hospitalization> p1, HospitalizationVo hospitalizationVo) {
        return this.baseMapper.selectPage(p1,hospitalizationVo);
    }
}
