package com.ruoyi.mixun.service.business.impl;

import com.google.common.collect.Lists;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.model.EnrollRecord;
import com.ruoyi.mixun.model.TaskDetail;
import com.ruoyi.mixun.model.UserEnroll;
import com.ruoyi.mixun.model.Userinfo;
import com.ruoyi.mixun.dto.business.EnrollListReply;
import com.ruoyi.mixun.dto.business.EnrollReply;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.TooManyRequestException;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.util.BuilderHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @Author:
 * @Description: com.ruoyi.mixun.shortmovieapi.service.task.impl
 * @Date: 2022/8/20 14:50
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.TaskServiceImpl")
@Slf4j
public class TaskServiceImpl implements ITaskService {

    @Autowired
    TaskDetailDao taskDetailDao;
    @Autowired
    EnrollRecordDao enrollRecordDao;
    @Autowired
    IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    UserEnrollDao userEnrollDao;
    @Autowired
    IUserinfoService userinfoService;


    @Override
    public EnrollListReply getEnrollList(Long uid, String mpAppid) {
        //获得签到列表
        List<EnrollListReply.EnrollInfo> enrollInfos = getEnrollList();
        UserEnroll ue = userEnrollDao.getByUid(uid);
        ue = Optional.ofNullable(ue).orElse(BuilderHelper.of(UserEnroll::new)
                .with(UserEnroll::setUid, uid)
                .with(UserEnroll::setEnrollCount, 0)
                .with(UserEnroll::setTotalAward, 0L)
                .build());

        return BuilderHelper.of(EnrollListReply::new)
                .with(EnrollListReply::setEnrollInfos, enrollInfos)
                .with(EnrollListReply::setDateStr, ue.getLastEnrollDate())
                .with(EnrollListReply::setEnrollDays, ue.getEnrollCount())
                .with(EnrollListReply::setTotalEnrollAward, ue.getTotalAward())
                .build();

    }

    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public EnrollReply enroll(Long uid) {
//        当前时间
        Date now = DateUtil.now();
        String nowStr = DateUtil.formatDate2(now);

        UserEnroll ue = userEnrollDao.getByUid(uid);
        if (ue != null && nowStr.equals(ue.getLastEnrollDate())) {
            throw new CustomException("今天已签到,请明天再来吧!");
        }
//        UserWalletBalance userWalletBalance = userWalletBalanceService.getUserWallet(uid);
//        if (Objects.isNull(userWalletBalance)) {
//            throw new CustomException("钱包不存在!");
//        }
        Userinfo userinfo = userinfoService.selectByUid(uid);
        int day = userinfo.getMemberLevel().intValue();
        //签到任务，更新钱包
        TaskDetail taskDetail = taskDetailDao.getEnrollReach(day, 0);
        if(Objects.isNull(taskDetail)){
            throw new CustomException("签到任务奖励为配置!");
        }
        if(taskDetail.getReward() <= 0){
            throw new CustomException("签到任务奖励小于等于0!");
        }
        EnrollRecord enrollRecord = BuilderHelper.of(EnrollRecord::new)
                .with(EnrollRecord::setUid, uid)
                .with(EnrollRecord::setDate, nowStr)
                .with(EnrollRecord::setReward, String.valueOf(taskDetail.getReward()))
                .with(EnrollRecord::setCreateTime, now)
                .with(EnrollRecord::setUpdateTime, now)
                .build();

        //添加签到记录
        if (enrollRecordDao.isExist(enrollRecord.getUid(), enrollRecord.getDate())) {
            throw new CustomException("今天已签到,请明天再来吧!");
        }

        if (!enrollRecordDao.insert(enrollRecord)) {
            log.error("更新签到信息失败,uid:{}, taskDetail:{}", uid, taskDetail);
            throw new TooManyRequestException();
        }

        if (!updateUserEnroll(ue, taskDetail, uid, nowStr, day)) {
            log.error("更新签到信息失败,uid:{}, ue:{}, taskDetail:{}, day:{}", uid, ue, taskDetail, day);
            throw new TooManyRequestException();
        }

        if (!userWalletBalanceService.doRecharge(uid, enrollRecord.getId(), FundSource.ATTENDANCE, 0, taskDetail.getReward(), 0)) {
            log.error("更新钱包失败,uid:{}, coin_amount:{}", uid, taskDetail);
            throw new CustomException("签到还未解锁,请明天再来!");
        }

        return BuilderHelper.of(EnrollReply::new)
                .with(EnrollReply::setEnrollDays, day)
                .with(EnrollReply::setEnrollAward, taskDetail.getReward())
                .build();
    }

    @Override
    public EnrollReply enrollV2(Long uid) {
        //        当前时间
        Date now = DateUtil.now();
        String nowStr = DateUtil.formatDate2(now);

        UserEnroll ue = userEnrollDao.getByUid(uid);
        if (ue != null && nowStr.equals(ue.getLastEnrollDate())) {
            throw new CustomException("今天已签到,请明天再来吧!");
        }

        Userinfo userinfo = userinfoService.selectByUid(uid);
//        int day = userinfo.getMemberLevel().intValue();
        int day = ue.getEnrollCount();
        //签到任务，更新钱包
        TaskDetail taskDetail = taskDetailDao.getEnrollReach(day, 0);
        if(Objects.isNull(taskDetail)){
            throw new CustomException("签到任务奖励为配置!");
        }
        if(taskDetail.getReward() <= 0){
            throw new CustomException("签到任务奖励小于等于0!");
        }
        EnrollRecord enrollRecord = BuilderHelper.of(EnrollRecord::new)
                .with(EnrollRecord::setUid, uid)
                .with(EnrollRecord::setDate, nowStr)
                .with(EnrollRecord::setReward, String.valueOf(taskDetail.getReward()))
                .with(EnrollRecord::setCreateTime, now)
                .with(EnrollRecord::setUpdateTime, now)
                .build();

        //添加签到记录
        if (enrollRecordDao.isExist(enrollRecord.getUid(), enrollRecord.getDate())) {
            throw new CustomException("今天已签到,请明天再来吧!");
        }

        if (!enrollRecordDao.insert(enrollRecord)) {
            log.error("更新签到信息失败,uid:{}, taskDetail:{}", uid, taskDetail);
            throw new TooManyRequestException();
        }

        if (!updateUserEnrollV2(ue, taskDetail, uid, nowStr, day)) {
            log.error("更新签到信息失败,uid:{}, ue:{}, taskDetail:{}, day:{}", uid, ue, taskDetail, day);
            throw new TooManyRequestException();
        }

        if (!userWalletBalanceService.doRecharge(uid, enrollRecord.getId(), FundSource.ATTENDANCE, 0, taskDetail.getReward(), 0)) {
            log.error("更新钱包失败,uid:{}, coin_amount:{}", uid, taskDetail);
            throw new CustomException("签到还未解锁,请明天再来!");
        }

        return BuilderHelper.of(EnrollReply::new)
                .with(EnrollReply::setEnrollDays, day +1)
                .with(EnrollReply::setEnrollAward, taskDetail.getReward())
                .build();
    }

    private List<EnrollListReply.EnrollInfo> getEnrollList() {
        List<TaskDetail> taskDetails = taskDetailDao.getEnrollList();
        List<EnrollListReply.EnrollInfo> enrollList = Lists.newArrayList();

        for (TaskDetail taskDetail : taskDetails) {
            enrollList.add(BuilderHelper.of(EnrollListReply.EnrollInfo::new)
                    .with(EnrollListReply.EnrollInfo::setDay, taskDetail.getDay())
                    .with(EnrollListReply.EnrollInfo::setAward, taskDetail.getReward())
                    .build());
        }
        return enrollList;
    }

    /**
     * 更新签到信息
     *
     * @param ue
     * @param taskDetail
     * @param uid
     * @param nowStr
     * @param day
     * @return
     */
    private boolean updateUserEnroll(UserEnroll ue, TaskDetail taskDetail, Long uid, String nowStr, Integer day) {

        if (ue == null) {
            LocalDateTime now = LocalDateTime.now();
            return userEnrollDao.insert(BuilderHelper.of(UserEnroll::new)
                    .with(UserEnroll::setUid, uid)
                    .with(UserEnroll::setTotalAward, Long.valueOf(taskDetail.getReward()))
                    .with(UserEnroll::setEnrollCount, 1)
                    .with(UserEnroll::setLastEnrollDate, nowStr)
                    .with(UserEnroll::setCreateAt, now)
                    .with(UserEnroll::setUpdateAt, now)
                    .build());
        } else {
            ue.setEnrollCount(day);
            ue.setTotalAward(taskDetail.getReward() + ue.getTotalAward());
            return userEnrollDao.update(ue, nowStr);
        }
    }

    /**
     * 更新签到信息
     *
     * @param ue
     * @param taskDetail
     * @param uid
     * @param nowStr
     * @param day
     * @return
     */
    private boolean updateUserEnrollV2(UserEnroll ue, TaskDetail taskDetail, Long uid, String nowStr, Integer day) {

        if (ue == null) {
            LocalDateTime now = LocalDateTime.now();
            return userEnrollDao.insert(BuilderHelper.of(UserEnroll::new)
                    .with(UserEnroll::setUid, uid)
                    .with(UserEnroll::setTotalAward, Long.valueOf(taskDetail.getReward()))
                    .with(UserEnroll::setEnrollCount, 1)
                    .with(UserEnroll::setLastEnrollDate, nowStr)
                    .with(UserEnroll::setCreateAt, now)
                    .with(UserEnroll::setUpdateAt, now)
                    .build());
        } else {
            ue.setEnrollCount(day+1);
            ue.setTotalAward(taskDetail.getReward() + ue.getTotalAward());
            return userEnrollDao.update(ue, nowStr);
        }
    }
}
