package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.medical.legacy.medical.entity.Consultation;
import com.ruoyi.medical.legacy.medical.entity.vo.ConsultationVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface ConsultationMapper extends BaseMapper<Consultation> {
    IPage<Consultation> selectPage(IPage<Consultation> p1,@Param("vo") ConsultationVo consultationVo);
}
