package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.entity.Dept;
import com.ruoyi.medical.legacy.model.vo.SysDeptQueryVo;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
public interface IDeptService extends IService<Dept> {

    IPage<Dept> selectPage(IPage<Dept> p1, SysDeptQueryVo sysDeptQueryVo);
}
