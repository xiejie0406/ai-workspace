package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IUserComplainInfoService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.UserComplainInfo;
import com.ruoyi.mixun.mapper.UserComplainInfoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户举报他人信息Service业务层处理
 *
 * @author meiguang
 * @date 2021-10-27
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserComplainInfoServiceImpl")
public class UserComplainInfoServiceImpl extends ServiceImpl<UserComplainInfoMapper, UserComplainInfo> implements IUserComplainInfoService {
    @Autowired
    private UserComplainInfoMapper userComplainInfoMapper;

    /**
     * 查询用户举报他人信息
     *
     * @param id 用户举报他人信息ID
     * @return 用户举报他人信息
     */
    @Override
    public UserComplainInfo selectUserComplainInfoById(Long id) {
        return userComplainInfoMapper.selectUserComplainInfoById(id);
    }

    /**
     * 查询用户举报他人信息列表
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 用户举报他人信息
     */
    @Override
    public List<UserComplainInfo> selectUserComplainInfoList(UserComplainInfo userComplainInfo) {
        return userComplainInfoMapper.selectUserComplainInfoList(userComplainInfo);
    }


    /**
     * 新增用户举报他人信息
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 结果
     */
    @Override
    public int insertUserComplainInfo(UserComplainInfo userComplainInfo) {
        userComplainInfo.setCreateTime(DateUtils.getNowDate());
        return userComplainInfoMapper.insertUserComplainInfo(userComplainInfo);
    }

    /**
     * 修改用户举报他人信息
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 结果
     */
    @Override
    public int updateUserComplainInfo(UserComplainInfo userComplainInfo) {
        return userComplainInfoMapper.updateUserComplainInfo(userComplainInfo);
    }

    /**
     * 批量删除用户举报他人信息
     *
     * @param ids 需要删除的用户举报他人信息ID
     * @return 结果
     */
    @Override
    public int deleteUserComplainInfoByIds(Long[] ids) {
        return userComplainInfoMapper.deleteUserComplainInfoByIds(ids);
    }

    /**
     * 删除用户举报他人信息信息
     *
     * @param id 用户举报他人信息ID
     * @return 结果
     */
    @Override
    public int deleteUserComplainInfoById(Long id) {
        return userComplainInfoMapper.deleteUserComplainInfoById(id);
    }

}
