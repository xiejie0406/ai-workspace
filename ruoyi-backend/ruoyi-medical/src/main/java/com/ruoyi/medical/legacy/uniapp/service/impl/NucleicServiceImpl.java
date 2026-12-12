package com.ruoyi.medical.legacy.uniapp.service.impl;

import com.ruoyi.medical.legacy.uniapp.entity.Nucleic;
import com.ruoyi.medical.legacy.medical.mapper.NucleicMapper;
import com.ruoyi.medical.legacy.uniapp.service.INucleicService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-04-02
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class NucleicServiceImpl extends ServiceImpl<NucleicMapper, Nucleic> implements INucleicService {

}
