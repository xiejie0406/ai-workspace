package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.ProductListDTO;

import java.util.List;

/**
 * 平台充值商品配置（包括折扣阶梯商品）Service接口
 *
 * @author meiguang
 * @date 2021-08-09
 */
public interface IProductService extends IService<Product> {
    /**
     * 查询平台充值商品配置（包括折扣阶梯商品）
     *
     * @param id 平台充值商品配置（包括折扣阶梯商品）ID
     * @return 平台充值商品配置（包括折扣阶梯商品）
     */
    public Product selectProductById(Integer id);

    /**
     * 查询平台充值商品配置（包括折扣阶梯商品）列表
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 平台充值商品配置（包括折扣阶梯商品）集合
     */
    public List<Product> selectProductList(Product product);

    /**
     * 联表查询
     *
     * @param product
     * @return
     */
    public List<ProductListDTO> selectJoinList(Product product);

    /**
     * 新增平台充值商品配置（包括折扣阶梯商品）
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 结果
     */
    public int insertProduct(Product product);

    /**
     * 修改平台充值商品配置（包括折扣阶梯商品）
     *
     * @param product 平台充值商品配置（包括折扣阶梯商品）
     * @return 结果
     */
    public int updateProduct(Product product);

}
