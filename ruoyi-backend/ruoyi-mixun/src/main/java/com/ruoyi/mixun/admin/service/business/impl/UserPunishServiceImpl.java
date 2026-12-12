package com.ruoyi.mixun.admin.service.business.impl;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.admin.service.business.IUserPunishService;
import com.ruoyi.mixun.admin.service.business.IUserinfoService;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.constant.UserPunishType;
import com.ruoyi.mixun.model.UserPunish;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.mapper.UserPunishMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 处罚：用户登录、聊天、提现、设备、身份证Service业务层处理
 *
 * @author meiguang
 * @date 2021-10-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserPunishServiceImpl")
public class UserPunishServiceImpl extends ServiceImpl<UserPunishMapper, UserPunish> implements IUserPunishService {
    @Autowired
    private UserPunishMapper userPunishMapper;
    @Autowired
    private IUserinfoService userinfoService;

    /**
     * 查询处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param id 处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 处罚：用户登录、聊天、提现、设备、身份证
     */
    @Override
    public UserPunish selectUserPunishById(Long id) {
        return userPunishMapper.selectUserPunishById(id);
    }

    /**
     * 查询处罚：用户登录、聊天、提现、设备、身份证列表
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 处罚：用户登录、聊天、提现、设备、身份证
     */
    @Override
    public List<UserPunish> selectUserPunishList(UserPunish userPunish) {
        return userPunishMapper.selectUserPunishList(userPunish);
    }


    /**
     * 新增处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 结果
     */
    @Override
    public int insertUserPunish(UserPunish userPunish) {
        userPunish.setCreateTime(DateUtils.getNowDate());
        userPunish.setUpdateTime(DateUtils.getNowDate());
        UserPunishType type = userPunish.getType();
        if(Objects.nonNull(userPunish.getUid()) && UserPunishType.PUBLISH_INFO.equals(type)){
            Userinfo userinfoNew = new Userinfo();
            userinfoNew.setUid(userPunish.getUid());
            List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
            if(CollUtil.isNotEmpty(userinfos)){
                Userinfo userinfo1 = userinfos.get(0);
                userinfo1.setUserStatus(0);
                int i1 = userinfoService.updateUserinfo(userinfo1);
            }
        }
        return userPunishMapper.insertUserPunish(userPunish);
    }

    /**
     * 修改处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param userPunish 处罚：用户登录、聊天、提现、设备、身份证
     * @return 结果
     */
    @Override
    public int updateUserPunish(UserPunish userPunish) {
        userPunish.setUpdateTime(DateUtils.getNowDate());
        return userPunishMapper.updateUserPunish(userPunish);
    }

    /**
     * 批量删除处罚：用户登录、聊天、提现、设备、身份证
     *
     * @param ids 需要删除的处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 结果
     */
    @Override
    public int deleteUserPunishByIds(Long[] ids) {
        return userPunishMapper.deleteUserPunishByIds(ids);
    }

    /**
     * 删除处罚：用户登录、聊天、提现、设备、身份证信息
     *
     * @param id 处罚：用户登录、聊天、提现、设备、身份证ID
     * @return 结果
     */
    @Override
    public int deleteUserPunishById(Long id) {
         return userPunishMapper.deleteUserPunishById(id);
    }

}
