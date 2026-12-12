package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.DoctorSchedule;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorScheduleQueryVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface IDoctorScheduleService extends IService<DoctorSchedule> {

    IPage<DoctorSchedule> selectPage(IPage<DoctorSchedule> iPage, DoctorScheduleQueryVo doctorScheduleQueryVo);
}
