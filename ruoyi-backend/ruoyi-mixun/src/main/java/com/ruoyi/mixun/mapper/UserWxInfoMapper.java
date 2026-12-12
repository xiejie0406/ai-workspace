package com.ruoyi.mixun.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.mixun.model.UserWxInfo;

import java.util.List;

/**
 * 用户微信Mapper接口
 *
 * @author ruoyi
 * @date 2021-08-06
 */
public interface UserWxInfoMapper extends BaseMapper<UserWxInfo> {
    /**
     * 查询用户微信
     *
     * @param id 用户微信ID
     * @return 用户微信
     */
    public UserWxInfo selectUserWxInfoById(Long id);

    /**
     * 查询用户微信列表
     *
     * @param userWxInfo 用户微信
     * @return 用户微信集合
     */
    public List<UserWxInfo> selectUserWxInfoList(UserWxInfo userWxInfo);


    /**
     * 新增用户微信
     *
     * @param userWxInfo 用户微信
     * @return 结果
     */
    public int insertUserWxInfo(UserWxInfo userWxInfo);

    /**
     * 修改用户微信
     *
     * @param userWxInfo 用户微信
     * @return 结果
     */
    public int updateUserWxInfo(UserWxInfo userWxInfo);

    /**
     * 删除用户微信
     *
     * @param id 用户微信ID
     * @return 结果
     */
    public int deleteUserWxInfoById(Long id);

    /**
     * 批量删除用户微信
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserWxInfoByIds(Long[] ids);

}
