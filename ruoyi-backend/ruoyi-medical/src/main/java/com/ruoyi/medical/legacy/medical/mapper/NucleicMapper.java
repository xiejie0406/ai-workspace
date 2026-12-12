package com.ruoyi.medical.legacy.medical.mapper;

import com.ruoyi.medical.legacy.medical.entity.vo.NucleicVo;
import com.ruoyi.medical.legacy.uniapp.entity.Nucleic;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiejie
 * @since 2024-04-02
 */
public interface NucleicMapper extends BaseMapper<Nucleic> {

    List<NucleicVo> getNucleicCount();
}
