package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserAlipayBinding;

import java.util.List;

/**
 * 用户支付宝绑定数据Mapper接口
 *
 * @author ruoyi
 * @date 2023-03-30
 */
public interface UserAlipayBindingMapper extends BaseMapper<UserAlipayBinding> {
    /**
     * 查询用户支付宝绑定数据
     *
     * @param id 用户支付宝绑定数据主键
     * @return 用户支付宝绑定数据
     */
    public UserAlipayBinding selectUserAlipayBindingById(Long id);

    /**
     * 查询用户支付宝绑定数据列表
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 用户支付宝绑定数据集合
     */
    public List<UserAlipayBinding> selectUserAlipayBindingList(UserAlipayBinding userAlipayBinding);

    /**
     * 新增用户支付宝绑定数据
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 结果
     */
    public int insertUserAlipayBinding(UserAlipayBinding userAlipayBinding);

    /**
     * 修改用户支付宝绑定数据
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 结果
     */
    public int updateUserAlipayBinding(UserAlipayBinding userAlipayBinding);

    /**
     * 删除用户支付宝绑定数据
     *
     * @param id 用户支付宝绑定数据主键
     * @return 结果
     */
    public int deleteUserAlipayBindingById(Long id);

    /**
     * 批量删除用户支付宝绑定数据
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteUserAlipayBindingByIds(Long[] ids);
}
