package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.medical.legacy.medical.entity.DoctorSchedule;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorScheduleQueryVo;
import com.ruoyi.medical.legacy.medical.mapper.DoctorScheduleMapper;
import com.ruoyi.medical.legacy.medical.service.IDoctorScheduleService;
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
public class DoctorScheduleServiceImpl extends ServiceImpl<DoctorScheduleMapper, DoctorSchedule> implements IDoctorScheduleService {

    @Override
    public IPage<DoctorSchedule> selectPage(IPage<DoctorSchedule> iPage, DoctorScheduleQueryVo doctorScheduleQueryVo) {

        IPage<DoctorSchedule> page = this.baseMapper.selectPage(iPage, doctorScheduleQueryVo);
        return page;
    }
}
