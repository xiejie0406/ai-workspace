package com.ruoyi.mixun.admin.service.business.impl;

import com.ruoyi.mixun.admin.service.business.IUserAlipayBindingService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.UserAlipayBinding;
import com.ruoyi.mixun.mapper.UserAlipayBindingMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户支付宝绑定数据Service业务层处理
 *
 * @author ruoyi
 * @date 2023-03-30
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserAlipayBindingServiceImpl")
public class UserAlipayBindingServiceImpl implements IUserAlipayBindingService {
    @Autowired
    private UserAlipayBindingMapper userAlipayBindingMapper;

    /**
     * 查询用户支付宝绑定数据
     *
     * @param id 用户支付宝绑定数据主键
     * @return 用户支付宝绑定数据
     */
    @Override
    public UserAlipayBinding selectUserAlipayBindingById(Long id) {
        return userAlipayBindingMapper.selectUserAlipayBindingById(id);
    }

    /**
     * 查询用户支付宝绑定数据列表
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 用户支付宝绑定数据
     */
    @Override
    public List<UserAlipayBinding> selectUserAlipayBindingList(UserAlipayBinding userAlipayBinding) {
        return userAlipayBindingMapper.selectUserAlipayBindingList(userAlipayBinding);
    }

    /**
     * 新增用户支付宝绑定数据
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 结果
     */
    @Override
    public int insertUserAlipayBinding(UserAlipayBinding userAlipayBinding) {
        userAlipayBinding.setCreateTime(DateUtils.getNowDate());
        return userAlipayBindingMapper.insertUserAlipayBinding(userAlipayBinding);
    }

    /**
     * 修改用户支付宝绑定数据
     *
     * @param userAlipayBinding 用户支付宝绑定数据
     * @return 结果
     */
    @Override
    public int updateUserAlipayBinding(UserAlipayBinding userAlipayBinding) {
        userAlipayBinding.setUpdateTime(DateUtils.getNowDate());
        return userAlipayBindingMapper.updateUserAlipayBinding(userAlipayBinding);
    }

    /**
     * 批量删除用户支付宝绑定数据
     *
     * @param ids 需要删除的用户支付宝绑定数据主键
     * @return 结果
     */
    @Override
    public int deleteUserAlipayBindingByIds(Long[] ids) {
        return userAlipayBindingMapper.deleteUserAlipayBindingByIds(ids);
    }

    /**
     * 删除用户支付宝绑定数据信息
     *
     * @param id 用户支付宝绑定数据主键
     * @return 结果
     */
    @Override
    public int deleteUserAlipayBindingById(Long id) {
        return userAlipayBindingMapper.deleteUserAlipayBindingById(id);
    }
}
