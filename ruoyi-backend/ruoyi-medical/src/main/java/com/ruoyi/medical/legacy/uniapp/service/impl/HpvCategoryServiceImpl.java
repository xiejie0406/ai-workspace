package com.ruoyi.medical.legacy.uniapp.service.impl;

import com.ruoyi.medical.legacy.uniapp.entity.HpvCategory;
import com.ruoyi.medical.legacy.uniapp.mapper.HpvCategoryMapper;
import com.ruoyi.medical.legacy.uniapp.service.IHpvCategoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-28
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class HpvCategoryServiceImpl extends ServiceImpl<HpvCategoryMapper, HpvCategory> implements IHpvCategoryService {

}
