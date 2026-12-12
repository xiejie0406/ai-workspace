package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IProductRewardsService;
import com.ruoyi.mixun.model.ProductRewards;
import com.ruoyi.mixun.mapper.ProductRewardsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 打赏商品Service业务层处理
 * 
 * @author ruoyi
 * @date 2024-06-18
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.ProductRewardsServiceImpl")
public class ProductRewardsServiceImpl implements IProductRewardsService
{
    @Autowired
    private ProductRewardsMapper productRewardsMapper;

    /**
     * 查询打赏商品
     * 
     * @param id 打赏商品主键
     * @return 打赏商品
     */
    @Override
    public ProductRewards selectProductRewardsById(Long id)
    {
        return productRewardsMapper.selectProductRewardsById(id);
    }

    /**
     * 查询打赏商品列表
     * 
     * @param productRewards 打赏商品
     * @return 打赏商品
     */
    @Override
    public List<ProductRewards> selectProductRewardsList(ProductRewards productRewards)
    {
        return productRewardsMapper.selectProductRewardsList(productRewards);
    }

    /**
     * 新增打赏商品
     * 
     * @param productRewards 打赏商品
     * @return 结果
     */
    @Override
    public int insertProductRewards(ProductRewards productRewards)
    {
        return productRewardsMapper.insertProductRewards(productRewards);
    }

    /**
     * 修改打赏商品
     * 
     * @param productRewards 打赏商品
     * @return 结果
     */
    @Override
    public int updateProductRewards(ProductRewards productRewards)
    {
        return productRewardsMapper.updateProductRewards(productRewards);
    }

    /**
     * 批量删除打赏商品
     * 
     * @param ids 需要删除的打赏商品主键
     * @return 结果
     */
    @Override
    public int deleteProductRewardsByIds(Long[] ids)
    {
        return productRewardsMapper.deleteProductRewardsByIds(ids);
    }

    /**
     * 删除打赏商品信息
     * 
     * @param id 打赏商品主键
     * @return 结果
     */
    @Override
    public int deleteProductRewardsById(Long id)
    {
        return productRewardsMapper.deleteProductRewardsById(id);
    }
}
