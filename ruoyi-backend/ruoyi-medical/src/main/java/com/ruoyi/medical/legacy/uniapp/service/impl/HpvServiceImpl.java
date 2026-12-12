package com.ruoyi.medical.legacy.uniapp.service.impl;

import com.ruoyi.medical.legacy.uniapp.entity.Hpv;
import com.ruoyi.medical.legacy.uniapp.mapper.HpvMapper;
import com.ruoyi.medical.legacy.uniapp.service.IHpvService;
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
public class HpvServiceImpl extends ServiceImpl<HpvMapper, Hpv> implements IHpvService {

}
