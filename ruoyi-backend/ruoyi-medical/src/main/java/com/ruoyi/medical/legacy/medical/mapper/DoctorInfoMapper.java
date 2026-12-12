package com.ruoyi.medical.legacy.medical.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.DoctorInfo;
import com.ruoyi.medical.legacy.model.vo.SysDoctorInfoQueryVo;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorCount;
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
public interface DoctorInfoMapper extends BaseMapper<DoctorInfo> {
    IPage<DoctorInfo> selectPage(IPage<DoctorInfo> p1,@Param("vo") SysDoctorInfoQueryVo sysDoctorInfoQueryVo);

    IPage<DoctorInfo> selectAll(IPage<DoctorInfo> p1,@Param("vo") SysDoctorInfoQueryVo sysDoctorInfoQueryVo);

    List<DoctorCount> getDoctorCount();

    List<DoctorInfo> getDoctorSchedule(@Param("startOfDay") LocalDateTime startOfDay,@Param("endOfDay") LocalDateTime endOfDay,@Param("deptId") Long deptId);
}
