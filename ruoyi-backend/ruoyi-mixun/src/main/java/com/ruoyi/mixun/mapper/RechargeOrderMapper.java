package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.dto.RechargeOrderCountDto;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * 用户充值记录（充值单） Mapper 接口
 * </p>
 *
 * @author sueyoung
 * @since 2022-08-15
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Repository("com.ruoyi.mixun.mapper.RechargeOrderMapper")
public interface RechargeOrderMapper extends BaseMapper<RechargeOrder> {

    /**
     * 查询用户充值记录（充值单）
     *
     * @param id 用户充值记录（充值单）主键
     * @return 用户充值记录（充值单）
     */
    public RechargeOrder selectRechargeOrderById(Long id);

    /**
     * 查询用户充值记录（充值单）列表
     *
     * @param rechargeOrder 用户充值记录（充值单）
     * @return 用户充值记录（充值单）集合
     */
    public List<RechargeOrder> selectRechargeOrderList(RechargeOrder rechargeOrder);

    /**
     * 新增用户充值记录（充值单）
     *
     * @param rechargeOrder 用户充值记录（充值单）
     * @return 结果
     */
    public int insertRechargeOrder(RechargeOrder rechargeOrder);

    /**
     * 修改用户充值记录（充值单）
     *
     * @param rechargeOrder 用户充值记录（充值单）
     * @return 结果
     */
    public int updateRechargeOrder(RechargeOrder rechargeOrder);

    /**
     * 删除用户充值记录（充值单）
     *
     * @param id 用户充值记录（充值单）主键
     * @return 结果
     */
    public int deleteRechargeOrderById(Integer id);

    /**
     * 批量删除用户充值记录（充值单）
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteRechargeOrderByIds(Integer[] ids);

}
