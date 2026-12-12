package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.medical.legacy.medical.entity.DoctorSchedule;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorScheduleQueryVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface DoctorScheduleMapper extends BaseMapper<DoctorSchedule> {

    public IPage<DoctorSchedule> selectPage(IPage<DoctorSchedule> page1, @Param("vo") DoctorScheduleQueryVo doctorScheduleQueryVo);

}
