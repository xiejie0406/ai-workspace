package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.ProductRewards;

import java.util.List;

/**
 * 打赏商品Mapper接口
 * 
 * @author ruoyi
 * @date 2024-06-18
 */
public interface ProductRewardsMapper extends BaseMapper<ProductRewards>
{
    /**
     * 查询打赏商品
     * 
     * @param id 打赏商品主键
     * @return 打赏商品
     */
    public ProductRewards selectProductRewardsById(Long id);

    /**
     * 查询打赏商品列表
     * 
     * @param productRewards 打赏商品
     * @return 打赏商品集合
     */
    public List<ProductRewards> selectProductRewardsList(ProductRewards productRewards);

    /**
     * 新增打赏商品
     * 
     * @param productRewards 打赏商品
     * @return 结果
     */
    public int insertProductRewards(ProductRewards productRewards);

    /**
     * 修改打赏商品
     * 
     * @param productRewards 打赏商品
     * @return 结果
     */
    public int updateProductRewards(ProductRewards productRewards);

    /**
     * 删除打赏商品
     * 
     * @param id 打赏商品主键
     * @return 结果
     */
    public int deleteProductRewardsById(Long id);

    /**
     * 批量删除打赏商品
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteProductRewardsByIds(Long[] ids);
}
