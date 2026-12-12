package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.ruoyi.medical.legacy.medical.entity.MedicalExpense;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalExpenseQueryVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface MedicalExpenseMapper extends BaseMapper<MedicalExpense> {

    public IPage<MedicalExpense> selectPage(IPage<MedicalExpense> page1, @Param("vo") MedicalExpenseQueryVo medicalExpenseQueryVo);
}
