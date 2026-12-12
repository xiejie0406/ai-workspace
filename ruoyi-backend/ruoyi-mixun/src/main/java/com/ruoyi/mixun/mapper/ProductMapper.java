package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.ProductListDTO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * 充值商品配置表 Mapper 接口
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.ProductMapper")
public interface ProductMapper extends BaseMapper<Product> {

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
