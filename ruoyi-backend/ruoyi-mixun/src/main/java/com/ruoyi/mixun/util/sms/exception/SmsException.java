package com.ruoyi.mixun.util.sms.exception;


import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.exception.ServiceException;

public class SmsException extends ServiceException {
    private static final long serialVersionUID = -1959789241200381555L;

    public SmsException() {
        super(ResultStatusEnum.SMS_EXCEPTION);
    }

    public SmsException(String message) {
        super(ResultStatusEnum.SMS_EXCEPTION.getCode(), message);
    }
}
