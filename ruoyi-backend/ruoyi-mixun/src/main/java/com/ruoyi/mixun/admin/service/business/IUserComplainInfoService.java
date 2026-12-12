package com.ruoyi.mixun.admin.service.business;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserComplainInfo;

import java.util.List;

/**
 * 用户举报他人信息Service接口
 *
 * @author meiguang
 * @date 2021-10-27
 */
public interface IUserComplainInfoService extends IService<UserComplainInfo> {
    /**
     * 查询用户举报他人信息
     *
     * @param id 用户举报他人信息ID
     * @return 用户举报他人信息
     */
    public UserComplainInfo selectUserComplainInfoById(Long id);

    /**
     * 查询用户举报他人信息列表
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 用户举报他人信息集合
     */
    public List<UserComplainInfo> selectUserComplainInfoList(UserComplainInfo userComplainInfo);


    /**
     * 新增用户举报他人信息
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 结果
     */
    public int insertUserComplainInfo(UserComplainInfo userComplainInfo);

    /**
     * 修改用户举报他人信息
     *
     * @param userComplainInfo 用户举报他人信息
     * @return 结果
     */
    public int updateUserComplainInfo(UserComplainInfo userComplainInfo);

    /**
     * 批量删除用户举报他人信息
     *
     * @param ids 需要删除的用户举报他人信息ID
     * @return 结果
     */
    public int deleteUserComplainInfoByIds(Long[] ids);

    /**
     * 删除用户举报他人信息信息
     *
     * @param id 用户举报他人信息ID
     * @return 结果
     */
    public int deleteUserComplainInfoById(Long id);
}
