package com.ruoyi.mixun.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.Product;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 充值商品配置表 服务类
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
public interface ProductDao extends IService<Product> {

    Product getProductByProductId(String productId);

    List<Product> getSysProductList();

    List<Product> getProductList(Integer osType);

    Product getByProductIdAndStatues(String productId);
}
