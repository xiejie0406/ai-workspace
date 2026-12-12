package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.model.UserinfoRecord;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.mapper.UserinfoRecordMapper;
import com.ruoyi.mixun.service.business.IUserinfoRecordService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 个人信息Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-07
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.UserinfoRecordServiceImpl")
public class UserinfoRecordServiceImpl extends ServiceImpl<UserinfoRecordMapper, UserinfoRecord> implements IUserinfoRecordService {
    @Autowired
    private UserinfoRecordMapper userinfoMapper;


    /**
     * 查询个人信息
     *
     * @param id 个人信息主键
     * @return 个人信息
     */
    @Override
    public UserinfoRecord selectUserinfoById(Long id) {
        return userinfoMapper.selectUserinfoById(id);
    }

    /**
     * 查询个人信息列表
     *
     * @param userinfo 个人信息
     * @return 个人信息
     */
    @Override
    public List<UserinfoRecord> selectUserinfoList(UserinfoRecord userinfo) {
        return userinfoMapper.selectUserinfoList(userinfo);
    }

    @Override
    public UserinfoRecord searchUser(UserinfoRecord userinfo, List<Long> excludeUidList) {
        Long uid = userinfo.getUid();
        UserinfoRecord userBy = selectByUid(uid);

        LambdaQueryWrapper<UserinfoRecord> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getAge()), UserinfoRecord::getAge, userinfo.getAge());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getSex()), UserinfoRecord::getSex, userinfo.getSex());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getCity()), UserinfoRecord::getCity, userinfo.getCity());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getConstellation()), UserinfoRecord::getConstellation, userinfo.getConstellation());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getHeight()), UserinfoRecord::getHeight, userinfo.getHeight());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getZodiac()), UserinfoRecord::getZodiac, userinfo.getZodiac());
        queryWrapper.eq(UserinfoRecord::getUserStatus, 1);
        queryWrapper.notIn(CollUtil.isNotEmpty(excludeUidList), UserinfoRecord::getUid, excludeUidList);
        queryWrapper.ne(StringUtils.isNotBlank(userBy.getSex()), UserinfoRecord::getSex, userBy.getSex());
        List<UserinfoRecord> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            throw new CustomException("没有符合条件的用户");
        }
        Random rand = new Random();
        return list.get(rand.nextInt(list.size()));
    }


    /**
     * 新增个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    @Override
    public int insertUserinfo(UserinfoRecord userinfo) {
        return userinfoMapper.insertUserinfo(userinfo);
    }

    /**
     * 修改个人信息
     *
     * @param userinfo 个人信息
     * @return 结果
     */
    @Override
    public int updateUserinfo(UserinfoRecord userinfo) {
        return userinfoMapper.updateUserinfo(userinfo);
    }

    @Override
    public boolean updateUserinfoByUid(UserinfoRecord userinfo) {
        LambdaUpdateWrapper<UserinfoRecord> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(UserinfoRecord::getUid, userinfo.getUid());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getNickname()), UserinfoRecord::getNickname, userinfo.getNickname());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getIcon()), UserinfoRecord::getIcon, userinfo.getIcon());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getCity()), UserinfoRecord::getCity, userinfo.getCity());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getSex()), UserinfoRecord::getSex, userinfo.getSex());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getAge()), UserinfoRecord::getAge, userinfo.getAge());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getConstellation()), UserinfoRecord::getConstellation, userinfo.getConstellation());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getHeight()), UserinfoRecord::getHeight, userinfo.getHeight());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getZodiac()), UserinfoRecord::getZodiac, userinfo.getZodiac());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getFaceScore()), UserinfoRecord::getFaceScore, userinfo.getFaceScore());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getPhone()), UserinfoRecord::getPhone, userinfo.getPhone());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getQrcode()), UserinfoRecord::getQrcode, userinfo.getQrcode());
        updateWrapper.set(Objects.nonNull(userinfo.getUserStatus()), UserinfoRecord::getUserStatus, userinfo.getUserStatus());
        return update(updateWrapper);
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

    @Override
    public boolean saveOrUpdateUserinfo(UserinfoRecord userinfo) {
        return super.saveOrUpdate(userinfo);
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


    public boolean updateMemberLevel(Long uid, Integer level) {
        LambdaUpdateWrapper<UserinfoRecord> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(UserinfoRecord::getUid, uid);
        updateWrapper.set(UserinfoRecord::getMemberLevel, level);
        return this.update(updateWrapper);
    }

    //简单的查询
    @Override
    public List selectSelf1(Map<String, Object> info) {
        return userinfoMapper.selectSelf1(info);
    }


    /*查询我们是否有这个二维码*/
    @Override
    public UserinfoRecord selectQrcode(Map<String, Object> map) {
        return userinfoMapper.selectQrcode(map);
    }


    /*修改用户信息*/
    @Override
    public int updateMember(Map<String, Object> map) {
        return userinfoMapper.updateMember(map);
    }


    @Override
    public int selectStatus(HashMap<String, Object> openiddmap) {
        return userinfoMapper.selectStatus(openiddmap);
    }

    @Override
    public UserinfoRecord selectByUid(Long uid) {
        LambdaQueryWrapper<UserinfoRecord> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(UserinfoRecord::getUid, uid);
        return getOne(wrapper);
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
