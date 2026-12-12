package com.ruoyi.medical.legacy.medical.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.ruoyi.medical.legacy.medical.entity.Dept;
import com.ruoyi.medical.legacy.model.vo.SysDeptQueryVo;
import com.ruoyi.medical.legacy.medical.mapper.DeptMapper;
import com.ruoyi.medical.legacy.medical.service.IDeptService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class DeptServiceImpl extends ServiceImpl<DeptMapper, Dept> implements IDeptService {

    @Override
    public IPage<Dept> selectPage(IPage<Dept> p1, SysDeptQueryVo sysDeptQueryVo) {
        return this.baseMapper.selectPage(p1,sysDeptQueryVo);
    }
}
