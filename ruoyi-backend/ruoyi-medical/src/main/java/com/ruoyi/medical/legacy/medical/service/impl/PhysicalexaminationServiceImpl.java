package com.ruoyi.medical.legacy.medical.service.impl;

import com.ruoyi.medical.legacy.medical.entity.Physicalexamination;
import com.ruoyi.medical.legacy.medical.mapper.PhysicalexaminationMapper;
import com.ruoyi.medical.legacy.medical.service.IPhysicalexaminationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class PhysicalexaminationServiceImpl extends ServiceImpl<PhysicalexaminationMapper, Physicalexamination> implements IPhysicalexaminationService {

}
