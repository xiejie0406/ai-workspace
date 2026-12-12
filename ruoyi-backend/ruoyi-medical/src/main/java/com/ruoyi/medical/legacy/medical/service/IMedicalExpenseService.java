package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.MedicalExpense;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalExpenseQueryVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
public interface IMedicalExpenseService extends IService<MedicalExpense> {
    IPage<MedicalExpense> selectPage(IPage<MedicalExpense> iPage, MedicalExpenseQueryVo medicalExpenseQueryVo);

}
