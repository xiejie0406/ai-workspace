package com.ruoyi.quartz.task;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.admin.service.business.IMessageSyncService;
import com.ruoyi.admin.service.business.IUserWalletBalanceService;
import com.ruoyi.admin.service.business.IUserinfoService;
import com.ruoyi.common.constant.FundSource;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.TimeUtil;
import com.ruoyi.domain.MessageSync;
import com.ruoyi.domain.UserWalletBalance;
import com.ruoyi.domain.Userinfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 定时任务调度测试
 *
 * @author ruoyi
 */
@Component("ryTask")
public class RyTask {
    public void ryMultipleParams(String s, Boolean b, Long l, Double d, Integer i) {
        System.out.println(StringUtils.format("执行多参方法： 字符串类型{}，布尔类型{}，长整型{}，浮点型{}，整形{}", s, b, l, d, i));
    }

    public void ryParams(String params) {
        System.out.println("执行有参方法：" + params);
    }

    public void ryNoParams() {
        System.out.println("执行无参方法");
    }


    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private IMessageSyncService messageSyncService;

    /**
     * 30天不充值就把免费积分和会员置为0吧
     */
    public void clearMemberPoints() {
        LocalDateTime plus = LocalDateTime.now().plus(-30, ChronoUnit.DAYS);
//        LambdaQueryWrapper<UserWalletBalance> queryWrapper = Wrappers.lambdaQuery();
//        queryWrapper.lt(UserWalletBalance::getLastRechargeTime, LocalDateTime.now().plus(-30, ChronoUnit.DAYS));
//        List<UserWalletBalance> list = userWalletBalanceService.list(queryWrapper);
//        用户钱包
        UserWalletBalance userWalletBalanceNew = new UserWalletBalance();
        userWalletBalanceNew.setLastRechargeTime(TimeUtil.toDate(plus));
        List<UserWalletBalance> list = userWalletBalanceService.selectUserWalletBalanceList(userWalletBalanceNew);
        for (UserWalletBalance userWalletBalance : list) {
            userWalletBalance.setMemberLevel(0);
            userWalletBalance.setFreePoints(0);
            int i = userWalletBalanceService.updateUserWalletBalance(userWalletBalance);
            if(i > 0){
                //扣积分记录
                userWalletBalanceService.addWalletLog(userWalletBalance.getUid(), 1,
                        userWalletBalance.getRechargePoints(), 0, userWalletBalance.getRechargePoints(),
                        userWalletBalance.getFreePoints(), -userWalletBalance.getFreePoints(), 0,
                        userWalletBalance.getRevenuePoints(), 0, userWalletBalance.getRevenuePoints(),
                        userWalletBalance.getUid(), FundSource.FREE_POINTS_EXPIRE, FundSource.FREE_POINTS_EXPIRE.getTypeName());
            }

            Long uid = userWalletBalance.getUid();
            Userinfo userinfoNew = new Userinfo();
            userinfoNew.setUid(uid);
            List<Userinfo> userinfos = userinfoService.selectUserinfoList(userinfoNew);
            if(CollUtil.isNotEmpty(userinfos)){
                Userinfo userinfo = userinfos.get(0);
                userinfo.setMemberLevel(0);
                userinfoService.updateUserinfo(userinfo);
            }
        }
    }

    /**
     * 清除超过24小时以外的非高赞的圈子消息
     */
    public void clearMessage() {
        LocalDateTime localDateTime = LocalDateTime.now().minusHours(24);
        MessageSync messageSync = new MessageSync();
        messageSync.setChatType(1l);
        messageSync.setLikeNum(0);
        messageSync.setCreateTime(TimeUtil.toDate(localDateTime));
        messageSyncService.removeMessageSyncByEntity(messageSync);

    }


}
