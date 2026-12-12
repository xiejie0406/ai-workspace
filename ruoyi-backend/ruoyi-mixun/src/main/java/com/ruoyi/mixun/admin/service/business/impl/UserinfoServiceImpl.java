package com.ruoyi.mixun.admin.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.admin.service.business.IUserinfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.admin.service.business.impl.UserinfoServiceImpl")
public class UserinfoServiceImpl implements IUserinfoService {
    @Autowired
    private UserinfoMapper userinfoMapper;

    /**
     * 查询个人信息
     *
     * @param id 信息主键
     * @return 个人信息
     */
    @Override
    public Userinfo selectUserinfoById(Long id) {
        return userinfoMapper.selectUserinfoById(id);
    }

    /**
     * 查询个人信息列表
     *
     * @param userinfo 个人信息
     * @return 个人信息
     */
    @Override
    public List<Userinfo> selectUserinfoList(Userinfo userinfo) {
        return userinfoMapper.selectUserinfoList(userinfo);
    }

    /**
     * 新增个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    @Override
    public int insertUserinfo(Userinfo userinfo) {
        return userinfoMapper.insertUserinfo(userinfo);
    }

    /**
     * 修改个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    @Override
    public int updateUserinfo(Userinfo userinfo) {
        return userinfoMapper.updateUserinfo(userinfo);
    }

    /**
     * 批量删除个人信息
     *
     * @param userids 需要删除的个人信息主键
     * @return 结果
     */
    @Override
    public int deleteUserinfoByUserids(Long[] userids) {
        return userinfoMapper.deleteUserinfoByUserids(userids);
    }

    /**
     * 删除个人信息信息
     *
     * @param userid 个人信息主键
     * @return 结果
     */
    @Override
    public int deleteUserinfoByUserid(Long userid) {
        return userinfoMapper.deleteUserinfoByUserid(userid);
    }

    /*插入信息*/
    @Override
    public int insertinfo(Map<String, Object> info) {
        return userinfoMapper.insertinfo(info);
    }

    /*查询微信号*/
    @Override
    public List selectAppId(Map<String, Object> info) {
        return userinfoMapper.selectAppId(info);
    }


    /*查询数据*/
    @Override
    public List selectUserinfo(Map<String, Object> info) {
        return userinfoMapper.selectUserinfo(info);
    }

    /*修改个人信息*/
    @Override
    public int updateinfo(Map<String, Object> info) {
        return userinfoMapper.updateinfo(info);
    }


    /*查询等级*/
    @Override
    public String selectV(Map<String, Object> info) {
        return userinfoMapper.selectV(info);
    }


    /*查询我们的个人信息*/
    @Override
    public List selectSelf(Map<String, Object> info) {
        return userinfoMapper.selectSelf(info);
    }


    /*查询我们购买的信息*/
    @Override
    public List selectBuy(List<Map> openid) {
        return userinfoMapper.selectBuy(openid);
    }

    /*策划发布的信息*/
    @Override
    public int updateSelf(Map<String, Object> info) {
        return userinfoMapper.updateSelf(info);
    }

    /*重新发布*/
    @Override
    public int aginSelf(Map<String, Object> info) {
        return userinfoMapper.aginSelf(info);
    }


    /*选择我们的随机数据*/
    @Override
    public List selectrandom(Map<String, Object> info) {
        return userinfoMapper.selectrandom(info);
    }


    /*修改我们的会员等级*/
    @Override
    public int updateV(HashMap<String, Object> openid) {
        return userinfoMapper.updateV(openid);
    }


    //简单的查询
    @Override
    public List selectSelf1(Map<String, Object> info) {
        return userinfoMapper.selectSelf1(info);
    }


    /*查询我们是否有这个二维码*/
    @Override
    public Userinfo selectQrcode(Map<String, Object> map) {
        return userinfoMapper.selectQrcode(map);
    }


    /*修改用户信息*/
    @Override
    public int updateMember(Map<String, Object> map) {
        return userinfoMapper.updateMember(map);
    }


    /*查询当前已发布的状态*/
    @Override
    public int selectStatus(HashMap<String, Object> openiddmap) {
        return userinfoMapper.selectStatus(openiddmap);
    }

    //通过openid来查询信息
    @Override
    public List<Map> selectBuy1(String openid1) {
        return userinfoMapper.selectBuy1(openid1);
    }

    //查询openid
    @Override
    public String selectopenid(String phone) {
        return userinfoMapper.selectopenid(phone);
    }
}
