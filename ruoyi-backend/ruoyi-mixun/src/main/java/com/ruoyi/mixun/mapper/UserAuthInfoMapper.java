package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserAuthInfo;

import java.util.List;

/**
 * 用户身份证认证信息Mapper接口
 *
 * @author meiguang
 * @date 2021-11-04
 */
public interface UserAuthInfoMapper extends BaseMapper<UserAuthInfo> {
    /**
     * 查询用户身份证认证信息
     *
     * @param id 用户身份证认证信息ID
     * @return 用户身份证认证信息
     */
    public UserAuthInfo selectUserAuthInfoById(Long id);

    /**
     * 查询用户身份证认证信息列表
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 用户身份证认证信息集合
     */
    public List<UserAuthInfo> selectUserAuthInfoList(UserAuthInfo userAuthInfo);


    /**
     * 新增用户身份证认证信息
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 结果
     */
    public int insertUserAuthInfo(UserAuthInfo userAuthInfo);

    /**
     * 修改用户身份证认证信息
     *
     * @param userAuthInfo 用户身份证认证信息
     * @return 结果
     */
    public int updateUserAuthInfo(UserAuthInfo userAuthInfo);

    /**
     * 删除用户身份证认证信息
     *
     * @param id 用户身份证认证信息ID
     * @return 结果
     */
    public int deleteUserAuthInfoById(Long id);

    /**
     * 批量删除用户身份证认证信息
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserAuthInfoByIds(Long[] ids);

}
