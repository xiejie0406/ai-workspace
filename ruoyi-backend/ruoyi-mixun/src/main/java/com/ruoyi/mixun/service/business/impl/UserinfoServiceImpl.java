package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.AdminUserInfoDto;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.UserinfoMapper;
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
@Service("com.ruoyi.mixun.service.business.impl.UserinfoServiceImpl")
public class UserinfoServiceImpl extends ServiceImpl<UserinfoMapper, Userinfo> implements IUserinfoService {
    @Autowired
    private UserinfoMapper userinfoMapper;


    /**
     * 查询个人信息
     *
     * @param id 个人信息主键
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

    @Override
    public Userinfo searchRandomOneUser(Userinfo userinfo, List<Long> excludeUidList) {
        Long uid = userinfo.getUid();
        Userinfo userBy = selectByUid(uid);

        LambdaQueryWrapper<Userinfo> queryWrapper = Wrappers.lambdaQuery();
        String age = userinfo.getAge();
        if(StringUtils.isNotBlank(age) && age.contains("-")){
            String[] ageArray = age.split("-");
            String ageStart = ageArray[0].equals("不限") ? "0" : ageArray[0];
            String ageEnd = ageArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, ageStart);
            queryWrapper.le(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, ageEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, userinfo.getAge());
        }
        //筛选性别
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getSex()), Userinfo::getSex, userinfo.getSex());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getCity()), Userinfo::getCity, userinfo.getCity());
        String constellation = userinfo.getConstellation();
        if(StringUtils.isNotBlank(constellation) && constellation.contains(",")){
            String[] constellationArray = constellation.split(",");
            queryWrapper.in(StringUtils.isNotBlank(userinfo.getConstellation()), Userinfo::getConstellation, constellationArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getConstellation()), Userinfo::getConstellation, userinfo.getConstellation());
        }
        String height = userinfo.getHeight();
        if(StringUtils.isNotBlank(height) && height.contains("-")){
            String[] heightArray = height.split("-");
            String heightStart = heightArray[0].equals("不限") ? "0" : heightArray[0];
            String heightEnd = heightArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, heightStart);
            queryWrapper.le(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, heightEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, userinfo.getHeight());
        }
        String zodiac = userinfo.getZodiac();
        if(StringUtils.isNotBlank(zodiac) && zodiac.contains(",")){
            String[] zodiacArray = zodiac.split(",");
            queryWrapper.in(StringUtils.isNotBlank(userinfo.getZodiac()), Userinfo::getZodiac, zodiacArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getZodiac()), Userinfo::getZodiac, userinfo.getZodiac());
        }
        queryWrapper.eq(Userinfo::getUserStatus, 1);
        queryWrapper.notIn(CollUtil.isNotEmpty(excludeUidList), Userinfo::getUid, excludeUidList);

        String sexSearch = userinfo.getSex();
        if(StringUtils.isBlank(sexSearch)){
            //当前登录用户性别
            String sex = userBy.getSex();
            if(StringUtils.isNotBlank(sex)){
                queryWrapper.ne(StringUtils.isNotBlank(userBy.getSex()), Userinfo::getSex, userBy.getSex());
            }else{
                //不能确定性别，默认推荐小于等于35女的
                queryWrapper.eq(Userinfo::getSex, 2);
                queryWrapper.le(Userinfo::getAge, 35);
            }
        }
        List<Userinfo> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            throw new CustomException("没有符合条件的用户");
        }
        Random rand = new Random();
        return list.get(rand.nextInt(list.size()));
    }

    @Override
    public List<Userinfo> searchUserList(Userinfo userinfo, List<Long> excludeUidList) {
        Long uid = userinfo.getUid();
        Userinfo userBy = selectByUid(uid);

        LambdaQueryWrapper<Userinfo> queryWrapper = Wrappers.lambdaQuery();
        String age = userinfo.getAge();
        if(StringUtils.isNotBlank(age) && age.contains("-")){
            String[] ageArray = age.split("-");
            String ageStart = ageArray[0].equals("不限") ? "0" : ageArray[0];
            String ageEnd = ageArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, ageStart);
            queryWrapper.le(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, ageEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, userinfo.getAge());
        }
        //筛选性别
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getSex()), Userinfo::getSex, userinfo.getSex());
        queryWrapper.eq(StringUtils.isNotBlank(userinfo.getCity()), Userinfo::getCity, userinfo.getCity());
        String constellation = userinfo.getConstellation();
        if(StringUtils.isNotBlank(constellation) && constellation.contains(",")){
            String[] constellationArray = constellation.split(",");
            queryWrapper.in(StringUtils.isNotBlank(userinfo.getConstellation()), Userinfo::getConstellation, constellationArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getConstellation()), Userinfo::getConstellation, userinfo.getConstellation());
        }
        String height = userinfo.getHeight();
        if(StringUtils.isNotBlank(height) && height.contains("-")){
            String[] heightArray = height.split("-");
            String heightStart = heightArray[0].equals("不限") ? "0" : heightArray[0];
            String heightEnd = heightArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, heightStart);
            queryWrapper.le(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, heightEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, userinfo.getHeight());
        }
        String zodiac = userinfo.getZodiac();
        if(StringUtils.isNotBlank(zodiac) && zodiac.contains(",")){
            String[] zodiacArray = zodiac.split(",");
            queryWrapper.in(StringUtils.isNotBlank(userinfo.getZodiac()), Userinfo::getZodiac, zodiacArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(userinfo.getZodiac()), Userinfo::getZodiac, userinfo.getZodiac());
        }
        queryWrapper.eq(Userinfo::getUserStatus, 1);
        queryWrapper.notIn(CollUtil.isNotEmpty(excludeUidList), Userinfo::getUid, excludeUidList);

        String sexSearch = userinfo.getSex();
        if(StringUtils.isBlank(sexSearch)){
            //当前登录用户性别
            String sex = userBy.getSex();
            if(StringUtils.isNotBlank(sex)){
                queryWrapper.ne(StringUtils.isNotBlank(userBy.getSex()), Userinfo::getSex, userBy.getSex());
            }else{
                //不能确定性别，默认推荐小于等于35女的
                queryWrapper.eq(Userinfo::getSex, 2);
                queryWrapper.le(Userinfo::getAge, 35);
            }
        }
        List<Userinfo> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            throw new CustomException("没有符合条件的用户");
        }
        return list;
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

    @Override
    public boolean updateUserinfoByUid(Userinfo userinfo) {
        LambdaUpdateWrapper<Userinfo> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(Userinfo::getUid, userinfo.getUid());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getNickname()), Userinfo::getNickname, userinfo.getNickname());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getIcon()), Userinfo::getIcon, userinfo.getIcon());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getCity()), Userinfo::getCity, userinfo.getCity());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getSex()), Userinfo::getSex, userinfo.getSex());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getAge()), Userinfo::getAge, userinfo.getAge());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getConstellation()), Userinfo::getConstellation, userinfo.getConstellation());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getHeight()), Userinfo::getHeight, userinfo.getHeight());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getZodiac()), Userinfo::getZodiac, userinfo.getZodiac());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getFaceScore()), Userinfo::getFaceScore, userinfo.getFaceScore());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getPhone()), Userinfo::getPhone, userinfo.getPhone());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getQrcode()), Userinfo::getQrcode, userinfo.getQrcode());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getContactQrcode()), Userinfo::getContactQrcode, userinfo.getContactQrcode());
        updateWrapper.set(Objects.nonNull(userinfo.getUserStatus()), Userinfo::getUserStatus, userinfo.getUserStatus());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getAboutMe()), Userinfo::getAboutMe, userinfo.getAboutMe());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getRemarkName()), Userinfo::getRemarkName, userinfo.getRemarkName());
        updateWrapper.set(StringUtils.isNotBlank(userinfo.getPersonalSign()), Userinfo::getPersonalSign, userinfo.getPersonalSign());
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
    public boolean saveOrUpdateUserinfo(Userinfo userinfo) {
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
        LambdaUpdateWrapper<Userinfo> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(Userinfo::getUid, uid);
        updateWrapper.set(Userinfo::getMemberLevel, level);
        return this.update(updateWrapper);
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


    @Override
    public int selectStatus(HashMap<String, Object> openiddmap) {
        return userinfoMapper.selectStatus(openiddmap);
    }

    @Override
    public Userinfo selectByUid(Long uid) {
//        根据id查询用户信息
        LambdaQueryWrapper<Userinfo> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Userinfo::getUid, uid);
        return getOne(wrapper);
    }

    @Override
    public List<Userinfo> selectListByUidList(List<Long> uidList) {
        LambdaQueryWrapper<Userinfo> wrapper = Wrappers.lambdaQuery();
        wrapper.in(Userinfo::getUid, uidList);
        return list(wrapper);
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

    public Integer getPrivilegeLevel(Integer memberLevel) {
        if (memberLevel < 2) {
            return 1;
        } else if (memberLevel < 9) {
            return 2;
        } else if (memberLevel < 14) {
            return 3;
        } else if (memberLevel < 20) {
            return 4;
        }
        return 0;
    }

    @Override
    public List<AdminUserInfoDto> selectNameIcon(List<Long> split) {
       return userinfoMapper.selectNameIcon(split);
    }

    @Override
    public AdminUserInfoDto selectNameIconById(Long uidBy) {
        return userinfoMapper.selectNameIconById(uidBy);
    }

    @Override
    public String selectNicknameByUId(Long uid) {
        return userinfoMapper.selectNicknameByUId(uid);
    }
}
