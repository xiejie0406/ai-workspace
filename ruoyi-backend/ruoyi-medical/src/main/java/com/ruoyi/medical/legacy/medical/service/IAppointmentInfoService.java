package com.ruoyi.medical.legacy.medical.service;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;

import com.ruoyi.medical.legacy.medical.entity.AppointmentInfo;
import com.ruoyi.medical.legacy.model.vo.SysAppointmentInfoQueryVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentHpvVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentInfoVo;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
public interface IAppointmentInfoService extends IService<AppointmentInfo> {

    IPage<AppointmentInfo> selectPage(IPage<AppointmentInfo> p1, SysAppointmentInfoQueryVo sysAppointmentInfoQueryVo);

    List<AppointmentInfoVo> getbyDocDeptAppointmentInfo(Long id,String s);

    List<AppointmentHpvVo> getbyHpvAppointment();
}
