package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.admin.service.business.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 登录信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-18
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserServiceImpl")
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private UserMapper userMapper;

    /**
     * 查询登录信息
     *
     * @param userid 登录信息主键
     * @return 登录信息
     */
    @Override
    public User selectUserByUserid(Long userid) {
        return userMapper.selectUserByUserid(userid);
    }

    /**
     * 查询登录信息列表
     *
     * @param user 登录信息
     * @return 登录信息
     */
    @Override
    public List<User> selectUserList(User user) {
        return userMapper.selectUserList(user);
    }

    /**
     * 新增登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    @Override
    public int insertUser(User user) {
        return userMapper.insertUser(user);
    }

    /**
     * 修改登录信息
     *
     * @param user 登录信息
     * @return 结果
     */
    @Override
    public int updateUser(User user) {
        return userMapper.updateUser(user);
    }

    /**
     * 批量删除登录信息
     *
     * @param userids 需要删除的登录信息主键
     * @return 结果
     */
    @Override
    public int deleteUserByUserids(Long[] userids) {
        return userMapper.deleteUserByUserids(userids);
    }

    /**
     * 删除登录信息信息
     *
     * @param userid 登录信息主键
     * @return 结果
     */
    @Override
    public int deleteUserByUserid(Long userid) {
        return userMapper.deleteUserByUserid(userid);
    }

    /*登录信息*/
    @Override
    public int insertinfo(Map<String, Object> info) {
        return userMapper.insertinfo(info);
    }


    /*查询登录*/
    @Override
    public List selectOpenid(Map<String, Object> info) {
        return userMapper.selectOpenid(info);
    }


    /*添加我们的昵称和头像*/
    @Override
    public List selectname(String otheropenid) {
        return userMapper.selectname(otheropenid);
    }


    /*查询用户的电话号码*/
    @Override
    public String selectPhone(String preopenid) {
        return userMapper.selectPhone(preopenid);
    }

    /*查询我们的登录信息*/
    @Override
    public List selectuserid(Map<String, Object> info) {
        return userMapper.selectuserid(info);
    }

    //查询有无当前账号
    @Override
    public List selectis(String openid) {
        return userMapper.selectis(openid);
    }

    //通过openid查询用户信息
    @Override
    public List selectuserinfo(Map<String, Object> info) {
        return userMapper.selectuserinfo(info);
    }

    //查询昵称和头像
    @Override
    public List<Map> selectinfo(Map<String, Object> info) {
        return userMapper.selectinfo(info);
    }

    //查询会员积分
    @Override
    public String selectmemberpoints(Map<String, Object> info) {
        return userMapper.selectmemberpoints(info);
    }

    //提现积分
    @Override
    public String selectsignpoints(Map<String, Object> info) {
        return userMapper.selectsignpoints(info);
    }

    //手机号查询openid
    @Override
    public String selectopenidh5(Map<String, Object> info) {
        return userMapper.selectopenidh5(info);
    }

    //查询我们的用户信息
    @Override
    public String selectphoneinfo(String unionId) {
        return userMapper.selectphoneinfo(unionId);
    }

    //获取红包
    @Override
    public String getred() {
        return userMapper.getred();
    }

    //红包数量减一
    @Override
    public int updateredok(Map<String, Object> info) {
        return userMapper.updateredok(info);
    }

    //添加我们的绑定关系
    @Override
    public int insertbindinfo(HashMap<String, Object> map) {
        return userMapper.insertbindinfo(map);
    }

    //查询之前是否有
    @Override
    public List<Map> selecthavebind(HashMap<String, Object> map) {
        return userMapper.selecthavebind(map);
    }

    //查询openid
    @Override
    public String selectOpenidby(String phone) {
        return userMapper.selectOpenidby(phone);
    }

    //ok
    @Override
    public List<Map> selectredok(String s) {
        return userMapper.selectredok(s);
    }

    //查询红包
    @Override
    public Map<String, Object> getredok() {
        return userMapper.getredok();
    }

    //查询编号
    @Override
    public String selectId(String phone) {
        return userMapper.selectId(phone);
    }

    @Override
    public int updateUserUnLockStatus(Long uid) {
        return userMapper.updateUserUnLockStatus(uid);
    }

    @Override
    public int updateUserUnLockTime(Long uid, LocalDateTime unlockTime) {
        return userMapper.updateUserUnLockTime(uid,unlockTime);
    }


}
