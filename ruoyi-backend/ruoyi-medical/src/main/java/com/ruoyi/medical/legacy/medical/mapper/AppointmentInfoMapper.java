package com.ruoyi.medical.legacy.medical.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;

import com.ruoyi.medical.legacy.medical.entity.AppointmentInfo;
import com.ruoyi.medical.legacy.model.vo.SysAppointmentInfoQueryVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentEchartVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentHpvVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentInfoVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
public interface AppointmentInfoMapper extends BaseMapper<AppointmentInfo> {
    IPage<AppointmentInfo> selectPage(IPage<AppointmentInfo> p1,@Param("vo") SysAppointmentInfoQueryVo sysAppointmentInfoQueryVo);

    List<AppointmentInfoVo> getbyDocDeptAppointmentInfo(@Param("userId") Long id,@Param("time") String time);

    List<AppointmentHpvVo> getAppointmentsByUserId(@Param("userId") Long userId);

    List<AppointmentEchartVo> getAppointmentInfoCounts();

    List<AppointmentInfo> getByStatusAndAppointmentInfo(@Param("status") int i, @Param("time") LocalDateTime time);
}
