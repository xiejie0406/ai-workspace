package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IProductService;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.ProductListDTO;
import com.ruoyi.mixun.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 平台充值商品配置（包括折扣阶梯商品）Service业务层处理
 *
 * @author meiguang
 * @date 2021-08-09
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.ProductServiceImpl")
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements IProductService {
    @Autowired
    private ProductMapper productMapper;

    /**
     * 查询平台充值商品配置（包括折扣阶梯商品）
     *
     * @param id 平台充值商品配置（包括折扣阶梯商品）ID
     * @return 平台充值商品配置（包括折扣阶梯商品）
     */
    @Override
    public Product selectProductById(Integer id) {
        return productMapper.selectProductById(id);
    }

    /**
     * 查询平台充值商品配置（包括折扣阶梯商品）列表
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 平台充值商品配置（包括折扣阶梯商品）
     */
    @Override
    public List<Product> selectProductList(Product product) {
        return productMapper.selectProductList(product);
    }

    /**
     * 联表查询
     *
     * @param product
     * @return
     */
    public List<ProductListDTO> selectJoinList(Product product) {
        return productMapper.selectJoinList(product);
    }

    /**
     * 新增平台充值商品配置（包括折扣阶梯商品）
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 结果
     */
    @Override
    public int insertProduct(Product product) {
//        product.setUpdateTime(DateUtils.getNowDate());
//        product.setCreateTime(DateUtils.getNowDate());
        return productMapper.insertProduct(product);
    }

    /**
     * 修改平台充值商品配置（包括折扣阶梯商品）
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 结果
     */
    @Override
    public int updateProduct(Product product) {
//        product.setUpdateTime(DateUtils.getNowDate());
        return productMapper.updateProduct(product);
    }


}
