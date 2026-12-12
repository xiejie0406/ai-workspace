package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IUserAuthInfoService;
import com.ruoyi.mixun.model.UserAuthInfo;
import com.ruoyi.mixun.mapper.UserAuthInfoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户身份证认证信息Service业务层处理
 *
 * @author meiguang
 * @date 2021-11-04
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserAuthInfoServiceImpl")
public class UserAuthInfoServiceImpl extends ServiceImpl<UserAuthInfoMapper, UserAuthInfo> implements IUserAuthInfoService {
    @Autowired
    private UserAuthInfoMapper userAuthInfoMapper;

    /**
     * 查询用户身份证认证信息
     *
     * @param id 用户身份证认证信息ID
     * @return 用户身份证认证信息
     */
    @Override
    public UserAuthInfo selectUserAuthInfoById(Long id) {
        return userAuthInfoMapper.selectUserAuthInfoById(id);
    }

    /**
     * 查询用户身份证认证信息列表
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 用户身份证认证信息
     */
    @Override
    public List<UserAuthInfo> selectUserAuthInfoList(UserAuthInfo userAuthInfo) {
        return userAuthInfoMapper.selectUserAuthInfoList(userAuthInfo);
    }


    /**
     * 新增用户身份证认证信息
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 结果
     */
    @Override
    public int insertUserAuthInfo(UserAuthInfo userAuthInfo) {
        return userAuthInfoMapper.insertUserAuthInfo(userAuthInfo);
    }

    /**
     * 修改用户身份证认证信息
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 结果
     */
    @Override
    public int updateUserAuthInfo(UserAuthInfo userAuthInfo) {
        return userAuthInfoMapper.updateUserAuthInfo(userAuthInfo);
    }

    /**
     * 批量删除用户身份证认证信息
     *
     * @param ids 需要删除的用户身份证认证信息ID
     * @return 结果
     */
    @Override
    public int deleteUserAuthInfoByIds(Long[] ids) {
        return userAuthInfoMapper.deleteUserAuthInfoByIds(ids);
    }

    /**
     * 删除用户身份证认证信息信息
     *
     * @param id 用户身份证认证信息ID
     * @return 结果
     */
    @Override
    public int deleteUserAuthInfoById(Long id) {
        return userAuthInfoMapper.deleteUserAuthInfoById(id);
    }

}
