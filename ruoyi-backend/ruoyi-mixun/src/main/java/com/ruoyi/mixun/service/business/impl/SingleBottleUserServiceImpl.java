package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.model.SingleBottleUser;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.SingleBottleUserMapper;
import com.ruoyi.mixun.service.business.ISingleBottleUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-05-21
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.SingleBottleUserServiceImpl")
public class SingleBottleUserServiceImpl extends ServiceImpl<SingleBottleUserMapper, SingleBottleUser> implements ISingleBottleUserService {
    @Autowired
    private SingleBottleUserMapper singleBottleUserMapper;

    @Override
    public List<SingleBottleUser> searchUserList(SingleBottleUser singleBottleUser, List<Long> excludeUidList) {
        Long uid = singleBottleUser.getUid();
        SingleBottleUser userBy = selectByUid(uid);

        LambdaQueryWrapper<SingleBottleUser> queryWrapper = Wrappers.lambdaQuery();
        String age = singleBottleUser.getAge();
        if(StringUtils.isNotBlank(age) && age.contains("-")){
            String[] ageArray = age.split("-");
            String ageStart = ageArray[0].equals("不限") ? "0" : ageArray[0];
            String ageEnd = ageArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(singleBottleUser.getAge()), SingleBottleUser::getAge, ageStart);
            queryWrapper.le(StringUtils.isNotBlank(singleBottleUser.getAge()), SingleBottleUser::getAge, ageEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getAge()), SingleBottleUser::getAge, singleBottleUser.getAge());
        }
        //筛选性别
        queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getSex()), SingleBottleUser::getSex, singleBottleUser.getSex());
        queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getCity()), SingleBottleUser::getCity, singleBottleUser.getCity());
        String constellation = singleBottleUser.getConstellation();
        if(StringUtils.isNotBlank(constellation) && constellation.contains(",")){
            String[] constellationArray = constellation.split(",");
            queryWrapper.in(StringUtils.isNotBlank(singleBottleUser.getConstellation()), SingleBottleUser::getConstellation, constellationArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getConstellation()), SingleBottleUser::getConstellation, singleBottleUser.getConstellation());
        }
        String height = singleBottleUser.getHeight();
        if(StringUtils.isNotBlank(height) && height.contains("-")){
            String[] heightArray = height.split("-");
            String heightStart = heightArray[0].equals("不限") ? "0" : heightArray[0];
            String heightEnd = heightArray[1];
            queryWrapper.ge(StringUtils.isNotBlank(singleBottleUser.getHeight()), SingleBottleUser::getHeight, heightStart);
            queryWrapper.le(StringUtils.isNotBlank(singleBottleUser.getHeight()), SingleBottleUser::getHeight, heightEnd);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getHeight()), SingleBottleUser::getHeight, singleBottleUser.getHeight());
        }
        String zodiac = singleBottleUser.getZodiac();
        if(StringUtils.isNotBlank(zodiac) && zodiac.contains(",")){
            String[] zodiacArray = zodiac.split(",");
            queryWrapper.in(StringUtils.isNotBlank(singleBottleUser.getZodiac()), SingleBottleUser::getZodiac, zodiacArray);
        }else{
            queryWrapper.eq(StringUtils.isNotBlank(singleBottleUser.getZodiac()), SingleBottleUser::getZodiac, singleBottleUser.getZodiac());
        }
        queryWrapper.eq(SingleBottleUser::getUserStatus, 1);
        queryWrapper.notIn(CollUtil.isNotEmpty(excludeUidList), SingleBottleUser::getUid, excludeUidList);

        String sexSearch = singleBottleUser.getSex();
        if(StringUtils.isBlank(sexSearch)){
            //当前登录用户性别
            String sex = userBy.getSex();
            if(StringUtils.isNotBlank(sex)){
                queryWrapper.ne(StringUtils.isNotBlank(userBy.getSex()), SingleBottleUser::getSex, userBy.getSex());
            }else{
                //不能确定性别，默认推荐小于等于35女的
                queryWrapper.eq(SingleBottleUser::getSex, 2);
                queryWrapper.le(SingleBottleUser::getAge, 35);
            }
        }
        List<SingleBottleUser> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            throw new CustomException("没有符合条件的用户");
        }
        return list;
    }

    @Override
    public SingleBottleUser selectByUid(Long uid) {
        QueryWrapper<SingleBottleUser> singleBottleUserQueryWrapper = new QueryWrapper<SingleBottleUser>().eq("uid", uid);
        return singleBottleUserMapper.selectOne(singleBottleUserQueryWrapper);
    }

    @Override
    public boolean updateUserinfoByUid(SingleBottleUser singleBottleUser) {
        LambdaUpdateWrapper<SingleBottleUser> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(SingleBottleUser::getUid, singleBottleUser.getUid());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getNickname()), SingleBottleUser::getNickname, singleBottleUser.getNickname());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getIcon()), SingleBottleUser::getIcon, singleBottleUser.getIcon());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getCity()), SingleBottleUser::getCity, singleBottleUser.getCity());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getSex()), SingleBottleUser::getSex, singleBottleUser.getSex());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getAge()), SingleBottleUser::getAge, singleBottleUser.getAge());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getConstellation()), SingleBottleUser::getConstellation, singleBottleUser.getConstellation());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getHeight()), SingleBottleUser::getHeight, singleBottleUser.getHeight());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getZodiac()), SingleBottleUser::getZodiac, singleBottleUser.getZodiac());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getFaceScore()), SingleBottleUser::getFaceScore, singleBottleUser.getFaceScore());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getPhone()), SingleBottleUser::getPhone, singleBottleUser.getPhone());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getQrcode()), SingleBottleUser::getQrcode, singleBottleUser.getQrcode());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getContactQrcode()), SingleBottleUser::getContactQrcode, singleBottleUser.getContactQrcode());
        updateWrapper.set(Objects.nonNull(singleBottleUser.getUserStatus()), SingleBottleUser::getUserStatus, singleBottleUser.getUserStatus());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getAboutMe()), SingleBottleUser::getAboutMe, singleBottleUser.getAboutMe());
        updateWrapper.set(StringUtils.isNotBlank(singleBottleUser.getRemarkName()), SingleBottleUser::getRemarkName, singleBottleUser.getRemarkName());
        return update(updateWrapper);
    }

}
