package com.ruoyi.mixun.admin.service.business;



import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.mixun.model.UserPunish;

import java.util.List;

/**
 * 处罚：用户登录、聊天、提现、设备、身份证Service接口
 *
 * @author meiguang
 * @date 2021-10-21
 */
public interface IUserPunishService extends IService<UserPunish> {
    /**
     * 查询处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param id 处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 处罚：用户登录、聊天、提现、设备、身份证
     */
    public UserPunish selectUserPunishById(Long id);

    /**
     * 查询处罚：用户登录、聊天、提现、设备、身份证列表
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 处罚：用户登录、聊天、提现、设备、身份证集合
     */
    public List<UserPunish> selectUserPunishList(UserPunish userPunish);


    /**
     * 新增处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 结果
     */
    public int insertUserPunish(UserPunish userPunish);

    /**
     * 修改处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 结果
     */
    public int updateUserPunish(UserPunish userPunish);

    /**
     * 批量删除处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param ids 需要删除的处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 结果
     */
    public int deleteUserPunishByIds(Long[] ids);

    /**
     * 删除处罚：用户登录、聊天、提现、设备、身份证信息
     *
     * @param id 处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 结果
     */
    public int deleteUserPunishById(Long id);
}
