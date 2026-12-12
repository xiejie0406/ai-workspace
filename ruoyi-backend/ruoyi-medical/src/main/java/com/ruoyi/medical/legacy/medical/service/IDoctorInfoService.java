package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.DoctorInfo;
import com.ruoyi.medical.legacy.model.vo.SysDoctorInfoQueryVo;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
public interface IDoctorInfoService extends IService<DoctorInfo> {

    IPage<DoctorInfo> selectPage(IPage<DoctorInfo> p1, SysDoctorInfoQueryVo sysDoctorInfoQueryVo);
    List<DoctorInfo> listByDepartmentName(String name);
    List<DoctorInfo> attachDepartmentNames(List<DoctorInfo> doctors);
}
