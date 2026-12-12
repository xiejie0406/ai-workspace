package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.medical.entity.Hospitalization;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.medical.legacy.medical.entity.vo.HospitalizationVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
public interface HospitalizationMapper extends BaseMapper<Hospitalization> {
    IPage<Hospitalization> selectPage(IPage<Hospitalization> p1, @Param("vo") HospitalizationVo hospitalizationVo);
}
