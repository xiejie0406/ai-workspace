package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.medical.legacy.medical.entity.MedicalExpense;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalExpenseQueryVo;
import com.ruoyi.medical.legacy.medical.mapper.MedicalExpenseMapper;
import com.ruoyi.medical.legacy.medical.service.IMedicalExpenseService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class MedicalExpenseServiceImpl extends ServiceImpl<MedicalExpenseMapper, MedicalExpense> implements IMedicalExpenseService {

    @Override
    public IPage<MedicalExpense> selectPage(IPage<MedicalExpense> iPage, MedicalExpenseQueryVo medicalExpenseQueryVo) {
        IPage<MedicalExpense> page = this.baseMapper.selectPage(iPage, medicalExpenseQueryVo);
        return page;
    }
}
