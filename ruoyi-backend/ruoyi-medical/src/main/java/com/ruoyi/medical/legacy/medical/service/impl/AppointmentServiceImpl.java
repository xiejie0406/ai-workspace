package com.ruoyi.medical.legacy.medical.service.impl;

import com.ruoyi.medical.legacy.medical.entity.Appointment;
import com.ruoyi.medical.legacy.medical.mapper.AppointmentMapper;
import com.ruoyi.medical.legacy.medical.service.IAppointmentService;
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
public class AppointmentServiceImpl extends ServiceImpl<AppointmentMapper, Appointment> implements IAppointmentService {

}
