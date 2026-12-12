package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class RongCloudUserRegisterFailException extends ServiceException {
    private static final long serialVersionUID = 666728249015247018L;

    public RongCloudUserRegisterFailException() {
        super(ResultStatusEnum.RONGCLOUD_USER_REGISTER_FAIL);
    }
}
