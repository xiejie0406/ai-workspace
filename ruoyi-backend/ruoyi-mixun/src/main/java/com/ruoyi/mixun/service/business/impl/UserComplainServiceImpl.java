package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.ruoyi.mixun.constant.AuditStatus;
import com.ruoyi.mixun.model.AppDictionary;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.model.UserComplainInfo;
import com.ruoyi.mixun.dto.business.UserComplainDTO;
import com.ruoyi.mixun.mapper.UserComplainInfoMapper;
import com.ruoyi.mixun.service.business.IAppDictionaryService;
import com.ruoyi.mixun.service.business.IMsgNotifyService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.UserComplainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.UserComplainServiceImpl")
@Slf4j
public class UserComplainServiceImpl extends ServiceImpl<UserComplainInfoMapper, UserComplainInfo> implements UserComplainService {


    @Autowired
    private UserComplainInfoMapper userComplainInfoMapper;
    @Autowired
    private IUserService userService;
    @Autowired
    private IMsgNotifyService msgNotifyService;
    @Autowired
    private IAppDictionaryService appDictionaryService;


    private static final String COMPLAIN_MSG_NOTIFY_TITLE = "违规信息通知";
    private static final String COMPLAIN_MSG_NOTIFY_CONTENT = "据平台用户反馈，您在平台发布的信息存在违规行为，平台将在1~3工作日内进行审核处理。如确认违规将限制您的交友使用。您当前仅可再查看10条交友信息，给您造成不便，敬请谅解";
    private static final String RECEIPT_REPORT = "感谢您对密询社区环境的关注与支持，您的举报已收悉。我们重视每一位用户的隐私保护，您的举报信息将严格保密，不会被泄露给被举报方或其他第三方。";


    @Override
    @com.ruoyi.mixun.integration.MixunTransactional
    public Boolean complain(UserComplainDTO userComplainDTO) {
        boolean result;
        User user = userService.getById(userComplainDTO.getUid());
        User reportedUser = userService.getById(userComplainDTO.getReportedUid());
        if (Objects.isNull(user) || Objects.isNull(reportedUser)) {
            log.error("用户投诉失败，投诉用户或被投诉用户不存在：uid={}, reportedUid={}", userComplainDTO.getUid(), userComplainDTO.getReportedUid());
            return false;
        }

        String content = COMPLAIN_MSG_NOTIFY_CONTENT;
        AppDictionary appDictionary = appDictionaryService.getAppDictionaryItemByKey("msgNotify", "complainContent");
        if(Objects.nonNull(appDictionary)){
            content = appDictionary.getItemValue();
        }

        // 保存实体
        UserComplainInfo userComplainInfo = save(userComplainDTO);
        //通知举报人成功
        MsgNotify msgNotify = new MsgNotify();
        msgNotify.setUid(userComplainDTO.getUid());
        msgNotify.setTitle("举报成功通知");
        msgNotify.setNotifyType(2);
        msgNotify.setMsgType(1);
        msgNotify.setContent(content);
        msgNotify.setCreateTime(new Date());
        msgNotifyService.insertMsgNotify(msgNotify);

        result = Objects.nonNull(userComplainInfo);
        return result;
    }

    /**
     * 保存实体
     *
     * @param userComplainDTO
     * @return
     */
    private UserComplainInfo save(UserComplainDTO userComplainDTO) {
        UserComplainInfo userComplainInfo = new UserComplainInfo();
        userComplainInfo.setUid(userComplainDTO.getUid());
        userComplainInfo.setReportedUid(userComplainDTO.getReportedUid());
        userComplainInfo.setComplainType(0);
        userComplainInfo.setReason(userComplainDTO.getReason());
        userComplainInfo.setDetail(userComplainDTO.getDetail());
        userComplainInfo.setStatus(AuditStatus.AUDIT_WAIT);
        Date reportTime = userComplainDTO.getReportTime();
        userComplainInfo.setCreateTime(Objects.nonNull(reportTime) ? reportTime : new Date());
        return userComplainInfoMapper.insert(userComplainInfo) >= 1 ? userComplainInfo : null;
    }


    @Override
    public Boolean needSendComplainNotify(Long uid) {
//        TODO 需统计男用户充值
//        User user = userBasicInfoService.getUserByIdWithCache(uid);
//        if (user.isMale()) {
//            if (userRechargeStatService.getUserRechargeTotalAmount(uid) < 50000) {
//                return true;
//            }
//        }
        return false;
    }

    @Override
    public Long countReported(Long uid) {
        if (Objects.isNull(uid)) {
            return 0L;
        }
        return ChainWrappers.lambdaQueryChain(userComplainInfoMapper)
                .eq(UserComplainInfo::getReportedUid, uid)
                .count();
    }

    @Override
    public Long countReport(Long uid) {
        if (Objects.isNull(uid)) {
            return 0L;
        }
        return ChainWrappers.lambdaQueryChain(userComplainInfoMapper)
                .eq(UserComplainInfo::getUid, uid)
                .count();
    }
}
