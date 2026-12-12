package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.ruoyi.medical.legacy.medical.entity.Hospitalization;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.vo.HospitalizationVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface HospitalizationService extends IService<Hospitalization> {

    IPage<Hospitalization> selectPage(IPage<Hospitalization> p1, HospitalizationVo hospitalizationVo);
}
