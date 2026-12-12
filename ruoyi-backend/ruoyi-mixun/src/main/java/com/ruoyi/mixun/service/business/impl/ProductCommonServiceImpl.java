package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.ProductCommon;
import com.ruoyi.mixun.mapper.ProductCommonMapper;
import com.ruoyi.mixun.service.business.IProductCommonService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.ProductCommonServiceImpl")
public class ProductCommonServiceImpl extends ServiceImpl<ProductCommonMapper, ProductCommon> implements IProductCommonService {

}
