package com.ruoyi.mixun.exception;


import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;

public class MobileExistException extends ServiceException {
    private static final long serialVersionUID = 7675885834500584711L;

    public MobileExistException() {
        super(ResultStatusEnum.MOBILE_EXIST);
    }
}
