package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.Consultation;
import com.ruoyi.medical.legacy.medical.entity.vo.ConsultationVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface ConsultationService extends IService<Consultation> {

    IPage<Consultation> selectPage(IPage<Consultation> p1, ConsultationVo consultationVo);
}
