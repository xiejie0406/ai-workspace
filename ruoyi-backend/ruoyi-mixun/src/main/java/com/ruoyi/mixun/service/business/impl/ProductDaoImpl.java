package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.mapper.ProductMapper;
import com.ruoyi.mixun.service.business.ProductDao;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 充值商品配置表 服务实现类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.ProductDaoImpl")
public class ProductDaoImpl extends ServiceImpl<ProductMapper, Product> implements ProductDao {

    @Override
    public Product getProductByProductId(String productId) {
        return this.lambdaQuery()
                .eq(Product::getProductId, productId)
                .one();
    }

    @Override
    public List<Product> getSysProductList() {
        return this.lambdaQuery()
                .eq(Product::getStatus, 1)
                .eq(Product::getIsDefault, 1)
                .orderByDesc(Product::getWeight)
                .list();

    }

    @Override
    public List<Product> getProductList(Integer osType) {
        return this.lambdaQuery()
                .eq(Product::getOsType, osType)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getWeight)
                .list();
    }


    @Override
    public Product getByProductIdAndStatues(String productId) {
        return this.lambdaQuery()
                .eq(Product::getProductId, productId)
                .eq(Product::getStatus, 1)
                .one();
    }

}
