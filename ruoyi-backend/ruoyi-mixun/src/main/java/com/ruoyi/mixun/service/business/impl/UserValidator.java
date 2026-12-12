package com.ruoyi.mixun.service.business.impl;

import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.common.utils.DateUtils;
import com.ruoyi.mixun.constant.OpFunctionType;
import com.ruoyi.mixun.model.UserCancelRecord;
import com.ruoyi.mixun.dto.business.UserPunishDTO;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.exception.OperationForbiddenException;
import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.service.business.UserCancelRecordService;
import com.ruoyi.mixun.service.business.UserPunishService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Objects;

@com.ruoyi.mixun.integration.MixunEnabled

@Component("com.ruoyi.mixun.service.business.impl.UserValidator")
@Slf4j
public class UserValidator {

    @Autowired
    private UserCancelRecordService cancelAccountRecordService;
    @Autowired
    private UserPunishService userPunishService;


    public void validateRegForbidden(Long uid) {
        log.info("检查{}登陆封禁状态：{}", uid);
        //一个小时内有注销记录，不能注册
        UserCancelRecord cancelRecord = cancelAccountRecordService.getCancelRecord(uid);
        if(Objects.nonNull(cancelRecord)){
            Date createTime = cancelRecord.getCreateTime();
            Date date = DateUtils.addHours(createTime, 1);
            if(date.after(new Date())){
                throw new CustomException("注销时间未满，请稍后再试");
            }
        }

    }


    public void validateLoginForbidden(Long uid) {
        log.info("检查{}登陆封禁状态：{}", uid);
        // 判断用户是否有登录权限
        UserPunishDTO adminUserBlacklistDTO = userPunishService.getLoginForbiddenRecord(uid);
        if (adminUserBlacklistDTO != null) {
            throw new CustomException("您的账号被限制");
//            OperationForbiddenException operationForbiddenException = new OperationForbiddenException(OpFunctionType.LOGIN);
//            operationForbiddenException.from(adminUserBlacklistDTO);
//            throw operationForbiddenException;
        }
//        Boolean hasCanceled = cancelAccountRecordService.hasCanceled(uid);
//        if (hasCanceled) {
//            throw new CustomException("账号已注销");
//            OperationForbiddenException operationForbiddenException = new OperationForbiddenException(OpFunctionType.LOGIN);
//            operationForbiddenException.setTitle("账号已注销");
//            throw operationForbiddenException;
//        }
    }
}
