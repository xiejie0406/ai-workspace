package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserCancelRecord;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.mapper.UserCancelRecordMapper;
import com.ruoyi.mixun.mapper.UserMapper;
import com.ruoyi.mixun.mapper.UserinfoMapper;
import com.ruoyi.mixun.service.business.UserCancelRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.UserCancelRecordServiceImpl")
@Slf4j
public class UserCancelRecordServiceImpl extends ServiceImpl<UserCancelRecordMapper, UserCancelRecord> implements UserCancelRecordService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private UserinfoMapper userinfoMapper;

    @Override
    public Boolean submit(Long uid) {
        //最近一个小时是否有注销记录
        Date date = DateUtils.addHours(new Date(), -1);
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .in("audit_status", 0, 1)
                .ge("create_time", date)
                .orderByDesc("id")
                .last("LIMIT 1");

        UserCancelRecord existedRecord = getOne(queryWrapper, false);
        if (existedRecord != null) {
            if (existedRecord.getAuditStatus() == 0) {
                throw new CustomException("当前账户已存在等待审核的注销申请");
            } else if (existedRecord.getAuditStatus() == 1) {
                throw new CustomException("当前账户已注销，无需重复注销");
            }
        }
        User byUserid = userMapper.selectUserByUserid(uid);

        UserCancelRecord cancelAccountRecord = new UserCancelRecord();
        cancelAccountRecord.setUid(uid);
        cancelAccountRecord.setAuditStatus(1);
        cancelAccountRecord.setPhone(byUserid.getPhone());
        boolean save = save(cancelAccountRecord);
        if(save){
//            LambdaUpdateWrapper<User> updateWrapper = Wrappers.lambdaUpdate();
//            updateWrapper.eq(User::getUid, uid);
//            User user = new User();
//            user.setStatus(1);
//            user.setCancelTime(new Date());
//            userMapper.update(user, updateWrapper);
//            new QueryWrapper<User>().eq("uid", uid).eq("")
            User user = userMapper.selectById(uid);
            user.setStatus(1);
            user.setCancelTime(new Date());
            userMapper.updateById(user);

//            TODO 添加用户注销状态
            LambdaUpdateWrapper<Userinfo> userinfoWrapper = Wrappers.lambdaUpdate();
            userinfoWrapper.eq(Userinfo::getUid, uid);
            Userinfo userinfo = new Userinfo();
            userinfo.setStatus(1);
            userinfoMapper.update(userinfo, userinfoWrapper);
        }
        return save;
    }

    @Override
    public Boolean cancel(Long uid) {
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .eq("audit_status", 0)
                .orderByDesc("id")
                .last("LIMIT 1");
        UserCancelRecord existedRecord = getOne(queryWrapper, false);

        if (existedRecord == null) {
            return false;
        }

        UpdateWrapper<UserCancelRecord> updateWrapper = Wrappers.update();
        updateWrapper
                .set("audit_status", 3)
                .eq("id", existedRecord.getId());
        return update(updateWrapper);
    }

    @Override
    public Boolean hasPendingRecord(Long uid) {
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .eq("audit_status", 0);
        return count(queryWrapper) > 0;
    }

    @Override
    public Boolean hasCanceled(Long uid) {
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .eq("audit_status", 1);
        return count(queryWrapper) > 0;
    }


    @Override
    public UserCancelRecord getCancelRecord(Long uid) {
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .eq("audit_status", 1)
                .last("limit 1")
                .orderByDesc("id");
        return getOne(queryWrapper);
    }


    //判断用户提交注销申请后是否在14天内上线
    @Override
    public Boolean isNeedAutoRevokeCancel(Long uid) {
        QueryWrapper<UserCancelRecord> queryWrapper = Wrappers.query();
        queryWrapper
                .eq("uid", uid)
                .eq("audit_status", 0);
        UserCancelRecord cancelAccountRecord = getOne(queryWrapper, false);
        if (null != cancelAccountRecord) {
//            求时间差值
            LocalDate now = LocalDate.now();
            LocalDate cancelDate = cancelAccountRecord.getCreateTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            int dayDiff = DateUtil.dayDiff(now, cancelDate);
            return dayDiff <= 14;
        }
        return false;
    }
}
