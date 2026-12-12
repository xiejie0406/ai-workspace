package com.ruoyi.medical.legacy.medical.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;

import com.ruoyi.medical.legacy.medical.entity.Dept;
import com.ruoyi.medical.legacy.model.vo.SysDeptQueryVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
public interface DeptMapper extends BaseMapper<Dept> {
    IPage<Dept> selectPage(IPage<Dept> p1, @Param("vo") SysDeptQueryVo sysDeptQueryVo);
}
