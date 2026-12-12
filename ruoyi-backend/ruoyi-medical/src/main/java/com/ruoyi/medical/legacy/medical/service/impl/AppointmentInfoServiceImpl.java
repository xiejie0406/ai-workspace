package com.ruoyi.medical.legacy.medical.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.medical.legacy.medical.entity.AppointmentInfo;
import com.ruoyi.medical.legacy.model.vo.SysAppointmentInfoQueryVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentHpvVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentInfoVo;
import com.ruoyi.medical.legacy.medical.mapper.AppointmentInfoMapper;
import com.ruoyi.medical.legacy.medical.service.IAppointmentInfoService;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class AppointmentInfoServiceImpl extends ServiceImpl<AppointmentInfoMapper, AppointmentInfo> implements IAppointmentInfoService {

    @Override
    public IPage<AppointmentInfo> selectPage(IPage<AppointmentInfo> p1, SysAppointmentInfoQueryVo sysAppointmentInfoQueryVo) {
        return this.baseMapper.selectPage(p1,sysAppointmentInfoQueryVo);
    }

    @Override
    public List<AppointmentInfoVo> getbyDocDeptAppointmentInfo(Long id,String s) {
        return this.baseMapper.getbyDocDeptAppointmentInfo(id,s);
    }

    @Override
    public List<AppointmentHpvVo> getbyHpvAppointment() {

        Long currentId = BaseContext.getCurrentId();
        return this.baseMapper.getAppointmentsByUserId(currentId);
    }
}
