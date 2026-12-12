package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserComplainInfo;

import java.util.List;

/**
 * 用户举报他人信息Mapper接口
 *
 * @author ruoyi
 * @date 2021-10-27
 */
public interface UserComplainInfoMapper extends BaseMapper<UserComplainInfo> {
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
     * 删除用户举报他人信息
     *
     * @param id 用户举报他人信息ID
     * @return 结果
     */
    public int deleteUserComplainInfoById(Long id);

    /**
     * 批量删除用户举报他人信息
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserComplainInfoByIds(Long[] ids);

}
