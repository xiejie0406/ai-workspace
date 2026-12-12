package com.ruoyi.medical.legacy.medical.service.impl;

import com.ruoyi.medical.legacy.medical.entity.DeptDetails;
import com.ruoyi.medical.legacy.medical.mapper.DeptDetailsMapper;
import com.ruoyi.medical.legacy.medical.service.IDeptDetailsService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-23
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class DeptDetailsServiceImpl extends ServiceImpl<DeptDetailsMapper, DeptDetails> implements IDeptDetailsService {

}
